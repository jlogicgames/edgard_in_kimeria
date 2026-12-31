package com.jlogicsoftware.kimeria;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.backends.headless.HeadlessPreferences;
import com.badlogic.gdx.controllers.Controller;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.BitmapFontCache;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.math.Vector2;
import com.jlogicsoftware.kimeria.world.Level;
import com.jlogicsoftware.kimeria.ui.HealerDialogue;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.input.GamepadInput;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.MetricsFont;
import com.jlogicsoftware.kimeria.testsupport.NoopBatch;
import com.jlogicsoftware.kimeria.ui.BookPage;
import com.jlogicsoftware.kimeria.ui.FontSizes;
import com.jlogicsoftware.kimeria.ui.HealerDialogueView;
import com.jlogicsoftware.kimeria.ui.IntroScreen;
import com.jlogicsoftware.kimeria.ui.KimeriaArms;
import com.jlogicsoftware.kimeria.ui.Menu;
import com.jlogicsoftware.kimeria.ui.MenuItem;
import com.jlogicsoftware.kimeria.ui.Overlay;
import com.jlogicsoftware.kimeria.ui.PlayfieldViewport;
import com.jlogicsoftware.kimeria.ui.TaleReader;
import com.jlogicsoftware.kimeria.ui.TaleSpreads;
import com.jlogicsoftware.kimeria.ui.TouchControls;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The tale so far (#775, D191) on the real KimeriaGame: the pause menu's item, the reader opened over the paused level and left
 * again, what is told when (the opening, the save, New Game, Continue), and its input: fresh presses only, the skip button, the
 * halves of the picture, the return from leaving (D164). A frame runs the updates in the order {@code render()} runs them.
 */
class KimeriaGameTaleTest {
    /** forest-1: no tutorial tale opens on a run there. */
    private static final int LEVEL = 1;
    private static final int SETTLE_FRAMES = 60;
    private static final float STEP = HeadlessLevelHarness.STEP;
    /** One update longer than any fade, reveal or input lock of the story. */
    private static final float LONG_ENOUGH = 30f;
    /** The pause menu's rows, in order. */
    private static final int RESUME_ROW = 0, RESTART_ROW = 1, TALE_ROW = 2, EXIT_ROW = 3;
    private static final float LEFT_HALF_X = 100f, RIGHT_HALF_X = 500f, MIDDLE_Y = 200f, BACK_ZONE_Y = 300f;
    /** The forest chapter's bit in the told mask (D200) and the spread it is on. */
    private static final int CHAPTER_BIT = 1 << TaleSpreads.FOREST_CHAPTER, PAGES_SPREAD = 7, CHAPTER_SPREAD = 12, SPREADS = 17;
    /** The healer's pieces a save of forest-1 or forest-2 without their flags counts as heard (#1227): absent keys are told, the dens and the tablet lie ahead. */
    private static final int HEARD = TaleSpreads.bit(TaleSpreads.FAIRY) | TaleSpreads.bit(TaleSpreads.THREAD) | TaleSpreads.bit(TaleSpreads.FAREWELL)
        | TaleSpreads.bit(TaleSpreads.WITCH) | TaleSpreads.bit(TaleSpreads.FIRE);

    @TempDir Path directory;
    private final HeadlessLevelHarness harness = new HeadlessLevelHarness();
    private final Vector2 cursor = new Vector2();
    private boolean touching, justTouched, padLeft, padRight, padConfirm, padBack, padStart;
    private KimeriaGame game;
    private Overlay overlay;
    private Batch batch;
    private HeadlessPreferences prefs;
    private SavedProgress progress;

    private Object get(String name) throws Exception { Field f = KimeriaGame.class.getDeclaredField(name); f.setAccessible(true); return f.get(game); }
    private void set(String name, Object value) throws Exception { Field f = KimeriaGame.class.getDeclaredField(name); f.setAccessible(true); f.set(game, value); }
    private Object call(String name, Class<?>[] types, Object... args) throws Exception {
        Method m = KimeriaGame.class.getDeclaredMethod(name, types); m.setAccessible(true); return m.invoke(game, args);
    }
    private void call(String name) throws Exception { call(name, new Class<?>[0]); }
    private Player player() throws Exception { return (Player) get("player"); }
    private Menu pauseMenu() throws Exception { return (Menu) get("pauseMenu"); }
    private String state() throws Exception { return String.valueOf(get("uiState")); }
    private boolean running() throws Exception { return (boolean) get("gameStarted"); }
    private int mask() throws Exception { return (int) get("taleMask"); }
    private TaleReader tale() throws Exception { return (TaleReader) get("tale"); }

    @BeforeEach void setUp() throws Exception {
        harness.setUp();
        Input scripted = Gdx.input;
        Gdx.input = (Input) Proxy.newProxyInstance(Input.class.getClassLoader(), new Class<?>[]{Input.class}, (p, m, args) -> switch (m.getName()) {
            case "getX" -> (int) cursor.x;
            case "getY" -> (int) cursor.y;
            case "justTouched" -> justTouched;
            case "isTouched" -> touching && (args == null || (int) args[0] == 0);
            default -> m.invoke(scripted, args);
        });
        harness.font = new MetricsFont(FontSizes.BODY);
        game = new KimeriaGame();
        Assets assets = harness.assets();
        OrthographicCamera camera = new OrthographicCamera();
        camera.setToOrtho(true, 640, 360);
        PlayfieldViewport viewport = new PlayfieldViewport(640, 360, camera) {
            @Override public Vector2 unproject(Vector2 v) { return v; }
        };
        overlay = new Overlay(assets, 640, 360, new KimeriaArms(assets));
        set("assets", assets);
        set("uiViewport", viewport);
        set("touchControls", new TouchControls(assets, game, viewport, 640, 360, true)); // a touch device: the skip button exists
        set("overlay", overlay);
        set("bookPage", new BookPage(harness.assets()));
        set("healerView", new HealerDialogueView(assets));
        set("arms", new KimeriaArms(assets));
        set("introMusic", Proxy.newProxyInstance(Music.class.getClassLoader(), new Class<?>[]{Music.class}, (p, m, args) -> null));
        set("gamepad", new GamepadInput() {
            @Override protected Controller controller() { return null; }
            @Override public boolean menuLeft() { return padLeft; }
            @Override public boolean menuRight() { return padRight; }
            @Override public boolean confirm() { return padConfirm; }
            @Override public boolean back() { return padBack; }
            @Override public boolean pausePressed() { return padStart; }
        });
        set("playSounds", false);
        prefs = new HeadlessPreferences(new FileHandle(directory.resolve("save.xml").toFile()));
        progress = new SavedProgress(prefs, KimeriaGame.levelNames().size());
        set("savedProgress", progress);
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

    private void startPlaying() throws Exception {
        load(LEVEL, false);
        finishLoading();
        frames(SETTLE_FRAMES);
        assertEquals("PLAYING", state());
    }

    /** The updates of {@code render()}, in its order, then the overlay; the story is not drawn. */
    private void frame() throws Exception {
        Object atStart = get("uiState");
        String start = atStart.toString();
        if (start.equals("TALE")) call("updateTale", new Class<?>[]{float.class}, STEP);
        if (start.equals("INTRO")) call("updateStory", new Class<?>[]{float.class}, STEP);
        call("updatePlay", new Class<?>[]{float.class, atStart.getClass(), boolean.class}, STEP, atStart, start.equals("PLAYING") || start.equals("PAUSED"));
        String now = state();
        if (!now.equals("PLAYING") && !now.equals("INTRO")) {
            overlay.beginFrame();
            game.renderOverlay(batch, atStart.equals(get("uiState")));
        } else set("justReturned", false);
        harness.pressed.clear();
        justTouched = padLeft = padRight = padConfirm = padBack = padStart = false;
    }

    private void frames(int count) throws Exception { for (int i = 0; i < count; i++) frame(); }

    /** A key that goes down: held and just pressed for the frame it is read in. */
    private void press(int key) throws Exception { harness.held.add(key); harness.pressed.add(key); frame(); }
    private void release(int key) throws Exception { harness.held.remove(key); frame(); }
    /** A whole tap: pressed in one frame, released the next. */
    private void tap(int key) throws Exception { press(key); release(key); }

    private void touchAt(float x, float y) throws Exception {
        cursor.set(x, y);
        touching = justTouched = true;
        frame();
        touching = false;
        frame();
    }

    /** The pause menu opened over a running level with the opening's spreads told, the reader not yet open. */
    private void pauseWithTale(int told) throws Exception {
        startPlaying();
        set("taleMask", told);
        game.togglePause();
        frame();
        assertEquals("PAUSED", state());
    }

    /** Chooses the "Tale so far" row of the pause menu with a real Enter and lets the key go. */
    private void openFromMenu() throws Exception {
        pauseMenu().selected = TALE_ROW;
        press(Input.Keys.ENTER);
        harness.held.remove(Input.Keys.ENTER);
        assertEquals("TALE", state());
    }

    // ---- the menu item ----

    @Test void theItemIsAlwaysThereWhateverWasToldAndSitsBetweenRestartAndExit() throws Exception {
        startPlaying();
        Menu menu = pauseMenu();
        assertEquals(0, mask());
        assertEquals(0, artifacts().pagesMask());
        assertEquals(4, menu.visibleCount(), "Resume, Restart Level, Tale so far, Exit to Menu: the whole book is in it from the start (D200)");
        assertTrue(menu.items.get(TALE_ROW).visible.getAsBoolean());
        assertFalse(menu.items.get(TALE_ROW).mark.getAsBoolean(), "nothing new in it");
        assertEquals("Tale so far", menu.items.get(TALE_ROW).label.get());
        assertEquals("Restart Level", menu.items.get(RESTART_ROW).label.get());
        assertEquals("Exit to Menu", menu.items.get(EXIT_ROW).label.get());
        set("taleMask", TaleSpreads.OPENING_MASK);
        assertEquals(4, menu.visibleCount());
        menu.selected = RESTART_ROW;
        menu.moveSelection(1);
        assertEquals(TALE_ROW, menu.selected, "the keyboard reaches it");
    }

    @Test void chooseTheItemReadLeaveAndTheGameIsStillPausedOnTheSameRow() throws Exception {
        pauseWithTale(TaleSpreads.OPENING_MASK);
        float x = player().position.x, y = player().position.y;
        openFromMenu();
        assertNotNull(tale());
        assertEquals(SPREADS, tale().spreadCount(), "the whole book");
        assertFalse(running(), "the level stays paused behind the reader");
        frames(SETTLE_FRAMES);
        assertEquals("TALE", state(), "nothing leaves by itself, and the held Enter that chose the row does nothing");
        assertEquals(0, tale().spread(), "the press that chose the row does not turn a spread either");
        assertEquals(x, player().position.x);
        assertEquals(y, player().position.y, "not even gravity ran: the level is untouched");
        press(Input.Keys.ESCAPE);
        assertEquals("PAUSED", state(), "back to the pause menu, not into the level");
        assertEquals(TALE_ROW, pauseMenu().selected, "the same item is selected");
        assertFalse(running());
        assertNull(tale(), "the blocks are let go");
        harness.held.clear();
        frames(SETTLE_FRAMES);
        assertEquals("PAUSED", state(), "the Esc that left did not also resume");
        pauseMenu().selected = RESUME_ROW;
        tap(Input.Keys.ENTER);
        frames(SETTLE_FRAMES); // the room comes back from the book first (D326)
        assertEquals("PLAYING", state());
        assertTrue(running());
    }

    @Test void restartAndExitStillWorkAfterVisitingTheReader() throws Exception {
        pauseWithTale(TaleSpreads.OPENING_MASK);
        openFromMenu();
        press(Input.Keys.ESCAPE);
        harness.held.clear();
        frame();
        pauseMenu().selected = RESTART_ROW;
        tap(Input.Keys.ENTER);
        assertEquals("LOADING", state(), "Restart Level");
        assertEquals(TaleSpreads.OPENING_MASK, mask(), "a restart does not forget what was told");
        finishLoading();
        frames(SETTLE_FRAMES);
        game.togglePause();
        frame();
        openFromMenu();
        press(Input.Keys.BACK);
        harness.held.clear();
        frame();
        pauseMenu().selected = EXIT_ROW;
        tap(Input.Keys.ENTER);
        assertEquals("MAIN_MENU", state(), "Exit to Menu");
        assertNull(tale());
    }

    @Test void aRunThatToldNothingHasTheWholeBookTornOutAndLeftAtTheFirstSpreadIsNoWayOut() throws Exception {
        pauseWithTale(0);
        openFromMenu();
        assertEquals(SPREADS, tale().spreadCount());
        for (int spread = 0; spread < SPREADS; spread++) for (int side = 0; side < 2; side++) assertFalse(tale().leafHeld(spread, side), "nothing told, nothing held");
        assertEquals(0, tale().spread());
        tap(Input.Keys.LEFT);
        assertEquals(TaleReader.MAP_SPREAD, tale().spread(), "back from the first spread is the map (D318)");
        tap(Input.Keys.LEFT);
        assertEquals("TALE", state(), "back at the map turns nothing and never leaves");
        assertEquals(TaleReader.MAP_SPREAD, tale().spread());
        tap(Input.Keys.RIGHT);
        assertEquals(0, tale().spread());
        harness.held.clear();
        for (int turn = 1; turn < SPREADS; turn++) { tap(Input.Keys.RIGHT); assertEquals(turn, tale().spread()); }
        tap(Input.Keys.RIGHT);
        assertEquals("TALE", state(), "nor does next at the last");
        assertEquals(SPREADS - 1, tale().spread());
    }

    // ---- what is told, saved and restored ----

    @Test void theOpeningTellsASpreadAsItsFirstLeafAppears() throws Exception {
        set("taleMask", TaleSpreads.ALL_MASK);
        call("newGame");
        assertEquals(0, mask(), "New Game starts the tale over");
        Method story = KimeriaGame.class.getDeclaredMethod("updateStory", float.class); story.setAccessible(true);
        IntroScreen intro = (IntroScreen) get("intro");
        story.invoke(game, 0.5f);
        assertEquals(0, mask(), "nothing is told while the book fades in");
        story.invoke(game, LONG_ENOUGH);
        assertEquals(0b01, mask(), "the first spread, as its left leaf appears");
        story.invoke(game, LONG_ENOUGH); story.invoke(game, LONG_ENOUGH); // the page is whole and its input lock has run out
        harness.held.add(Input.Keys.K); harness.pressed.add(Input.Keys.K);
        assertEquals(1, intro.pageIndex(), "both leaves of the first spread");
        assertEquals(0b01, mask(), "still the first spread");
        story.invoke(game, 0f);
        harness.held.clear(); harness.pressed.clear();
        assertEquals(0b01, mask(), "the spread is turning: the next one has not appeared");
        story.invoke(game, LONG_ENOUGH);
        assertEquals(TaleSpreads.OPENING_MASK, mask(), "the second spread as its left leaf appears");
    }

    @Test void skippingTheOpeningEarlyTellsOnlyWhatWasReached() throws Exception {
        call("newGame");
        Method story = KimeriaGame.class.getDeclaredMethod("updateStory", float.class); story.setAccessible(true);
        story.invoke(game, LONG_ENOUGH);
        assertEquals(0b01, mask());
        harness.held.add(Input.Keys.ESCAPE); harness.pressed.add(Input.Keys.ESCAPE);
        story.invoke(game, 0f);
        assertEquals(IntroScreen.State.FADE_OUT, ((IntroScreen) get("intro")).state());
        harness.held.clear(); harness.pressed.clear();
        story.invoke(game, LONG_ENOUGH);
        assertEquals("LOADING", state());
        assertEquals(0b01, mask(), "the second spread was never shown, so it is never offered");
    }

    @Test void skippingTheOpeningBeforeItAppearsTellsNothing() throws Exception {
        call("newGame");
        Method story = KimeriaGame.class.getDeclaredMethod("updateStory", float.class); story.setAccessible(true);
        story.invoke(game, 0.1f);
        harness.held.add(Input.Keys.ESCAPE); harness.pressed.add(Input.Keys.ESCAPE);
        story.invoke(game, 0f);
        harness.held.clear(); harness.pressed.clear();
        story.invoke(game, LONG_ENOUGH);
        assertEquals("LOADING", state());
        assertEquals(0, mask());
        finishLoading();
        frames(SETTLE_FRAMES);
        game.togglePause();
        frame();
        assertTrue(pauseMenu().items.get(TALE_ROW).visible.getAsBoolean(), "the item is there with nothing told");
    }

    @Test void continueShowsExactlyWhatTheSaveKnewNotWhatWasToldAfterIt() throws Exception {
        progress.setChapterTold(ChapterSeam.FOREST, false); // a run still in the forest: the chapter is not told
        progress.save(1, 0b01);
        set("taleMask", TaleSpreads.OPENING_MASK); // told in memory after the last save
        call("exitToMainMenu");
        call("continueGame");
        assertEquals(0b01 | HEARD, mask(), "the save's spreads only, and the healer's pieces its flags say were heard");
        assertEquals("LOADING", state());
    }

    @Test void continueFromALegacySaveShowsTheOpeningAndTheForestChapterItCountsAsTold() throws Exception {
        prefs.putInteger(Settings.KEY_NEXT_LEVEL, 1);
        prefs.putInteger(Settings.KEY_LEVEL_ORDER, Settings.LEVEL_ORDER);
        prefs.flush();
        progress.reload();
        set("taleMask", 0);
        call("continueGame");
        assertEquals(TaleSpreads.OPENING_MASK | CHAPTER_BIT | HEARD, mask(), "no flag key counts as told (D192): the book holds the chapter, which its seam can no longer tell (D200)");
    }

    @Test void newGameOverASaveClearsItsToldSpreadsAndTheEndingDoes() throws Exception {
        progress.save(1, TaleSpreads.ALL_MASK);
        assertTrue(progress.exists());
        call("newGame");
        assertEquals(0, mask());
        assertFalse(progress.exists());
        assertFalse(prefs.contains(Settings.KEY_TALE_UNLOCKED));
        progress.save(1, TaleSpreads.ALL_MASK);
        set("taleMask", TaleSpreads.ALL_MASK);
        set("currentLevelIndex", KimeriaGame.levelNames().size() - 1);
        game.loadNextLevel();
        call("closeMap");
        assertEquals("ENDING", state());
        Method story = KimeriaGame.class.getDeclaredMethod("updateStory", float.class); story.setAccessible(true);
        story.invoke(game, LONG_ENOUGH);
        harness.held.add(Input.Keys.ESCAPE); harness.pressed.add(Input.Keys.ESCAPE);
        story.invoke(game, 0f);
        harness.held.clear(); harness.pressed.clear();
        story.invoke(game, LONG_ENOUGH);
        assertEquals("MAIN_MENU", state());
        assertEquals(0, mask());
        assertFalse(prefs.contains(Settings.KEY_TALE_UNLOCKED));
    }

    // ---- input ----

    @Test void aButtonHeldWhenTheReaderOpensDoesNothingUntilItIsPressedAgain() throws Exception {
        pauseWithTale(TaleSpreads.OPENING_MASK);
        pauseMenu().selected = TALE_ROW;
        press(Input.Keys.ENTER); // the press that chose the row stays down
        assertEquals("TALE", state());
        frames(5);
        assertEquals(0, tale().spread(), "held, not a new press");
        release(Input.Keys.ENTER);
        tap(Input.Keys.ENTER);
        assertEquals(1, tale().spread(), "released, then pressed: a fresh press turns");
    }

    @Test void freshPressesTurnForwardAndBackAndNextAtTheEndDoesNotLeave() throws Exception {
        pauseWithTale(TaleSpreads.OPENING_MASK);
        openFromMenu();
        release(Input.Keys.ENTER);
        tap(Input.Keys.RIGHT);
        assertEquals(1, tale().spread());
        for (int i = 0; i < SPREADS - 2; i++) tap(Input.Keys.RIGHT);
        tap(Input.Keys.ENTER);
        tap(Input.Keys.SPACE);
        assertEquals(SPREADS - 1, tale().spread(), "the last spread stays");
        assertEquals("TALE", state(), "and next there never leaves");
        tap(Input.Keys.LEFT);
        assertEquals(SPREADS - 2, tale().spread());
        for (int i = 0; i < SPREADS - 1; i++) tap(Input.Keys.LEFT);
        assertEquals(TaleReader.MAP_SPREAD, tale().spread());
        tap(Input.Keys.SPACE);
        assertEquals(0, tale().spread());
        tap(Input.Keys.SPACE);
        assertEquals(1, tale().spread(), "Space and Enter go forward too");
        padLeft = true; frame();
        assertEquals(0, tale().spread(), "the pad's left");
        padRight = true; frame();
        assertEquals(1, tale().spread(), "the pad's right");
        padLeft = true; frame();
        padConfirm = true; frame();
        assertEquals(1, tale().spread(), "the pad's confirm");
        assertEquals("TALE", state());
    }

    @Test void theReadersMapStandsHimOnTheStopOfTheLevelInPlay() throws Exception {
        pauseWithTale(TaleSpreads.OPENING_MASK);
        openFromMenu();
        Field stop = TaleReader.class.getDeclaredField("mapStop");
        stop.setAccessible(true);
        assertTrue(LEVEL > 0);
        assertEquals(LEVEL, stop.get(tale()));
    }

    @Test void theLowerLeftOfThePictureTurnsBackAndTheRestOn() throws Exception {
        pauseWithTale(TaleSpreads.OPENING_MASK);
        openFromMenu();
        harness.held.clear();
        frame();
        touchAt(RIGHT_HALF_X, MIDDLE_Y);
        assertEquals(1, tale().spread(), "a tap on the page goes on");
        for (int i = 0; i < SPREADS - 1; i++) touchAt(RIGHT_HALF_X, MIDDLE_Y);
        assertEquals(SPREADS - 1, tale().spread(), "and stops at the last");
        for (int i = 0; i < SPREADS - 2; i++) touchAt(LEFT_HALF_X, BACK_ZONE_Y);
        assertEquals(1, tale().spread());
        touchAt(LEFT_HALF_X, BACK_ZONE_Y);
        assertEquals(0, tale().spread(), "a tap on the lower left goes back");
        touchAt(LEFT_HALF_X, BACK_ZONE_Y);
        assertEquals(TaleReader.MAP_SPREAD, tale().spread());
        touchAt(LEFT_HALF_X, BACK_ZONE_Y);
        assertEquals(TaleReader.MAP_SPREAD, tale().spread());
        touchAt(LEFT_HALF_X, MIDDLE_Y);
        assertEquals(0, tale().spread(), "above the back zone a tap on the left goes on");
        assertEquals("TALE", state());
    }

    /** Opens the reader on the opening's spreads with every key up, then lets one way of leaving act. */
    private void leaveBy(Runnable how) throws Exception {
        pauseWithTale(TaleSpreads.OPENING_MASK);
        openFromMenu();
        harness.held.clear();
        frame();
        how.run();
        assertEquals("PAUSED", state());
        assertEquals(TALE_ROW, pauseMenu().selected);
        assertFalse(running());
        harness.held.clear();
        frames(SETTLE_FRAMES);
        assertEquals("PAUSED", state(), "one press leaves once and does not also resume");
    }

    private Runnable key(int key) { return () -> { try { press(key); } catch (Exception e) { throw new IllegalStateException(e); } }; }

    @Test void escapeLeaves() throws Exception { leaveBy(key(Input.Keys.ESCAPE)); }
    @Test void androidBackLeaves() throws Exception { leaveBy(key(Input.Keys.BACK)); }
    @Test void thePadsBackLeaves() throws Exception { leaveBy(() -> { padBack = true; try { frame(); } catch (Exception e) { throw new IllegalStateException(e); } }); }
    @Test void thePadsStartLeaves() throws Exception { leaveBy(() -> { padStart = true; try { frame(); } catch (Exception e) { throw new IllegalStateException(e); } }); }

    @Test void theSkipButtonLeavesAndTheSameTapNeverAlsoTurnsASpread() throws Exception {
        pauseWithTale(TaleSpreads.OPENING_MASK);
        openFromMenu();
        harness.held.clear();
        frame();
        TaleReader reader = tale();
        touchAt(TouchControls.SKIP_X, TouchControls.SKIP_Y); // inside the right half of the picture too
        assertEquals("PAUSED", state());
        assertEquals(0, reader.spread(), "leaving, not turning");
        assertEquals(TALE_ROW, pauseMenu().selected);
    }

    @Test void thePressThatBringsThePlayerBackNeitherTurnsNorLeavesAndNothingAnswersWhileAway() throws Exception {
        pauseWithTale(TaleSpreads.OPENING_MASK);
        openFromMenu();
        harness.held.clear();
        frame();
        game.pause();
        assertEquals("TALE", state(), "the reader is a plain screen: leaving the window keeps it open");
        assertFalse(running());
        frame();
        for (int key : new int[]{Input.Keys.RIGHT, Input.Keys.ESCAPE}) {
            press(key);
            release(key);
            assertEquals("TALE", state(), "while away " + Input.Keys.toString(key));
            assertEquals(0, tale().spread());
        }
        padRight = true; frame();
        padBack = true; frame();
        assertEquals("TALE", state());
        assertEquals(0, tale().spread(), "a pad read in the background answers nothing");
        game.resume();
        press(Input.Keys.RIGHT); // the return frame
        assertEquals("TALE", state());
        assertEquals(0, tale().spread(), "the press that brought the player back turns nothing");
        release(Input.Keys.RIGHT);
        game.pause();
        game.resume();
        press(Input.Keys.ESCAPE);
        assertEquals("TALE", state(), "nor leaves");
        release(Input.Keys.ESCAPE);
        tap(Input.Keys.RIGHT);
        assertEquals(1, tale().spread(), "the next press is an ordinary one");
        tap(Input.Keys.ESCAPE);
        assertEquals("PAUSED", state());
    }

    @Test void nothingInTheReaderReachesTheLevelAndLeavingTheWindowThereBreaksNothing() throws Exception {
        pauseWithTale(TaleSpreads.OPENING_MASK);
        openFromMenu();
        harness.held.clear();
        float x = player().position.x, y = player().position.y;
        for (int key : new int[]{Input.Keys.SPACE, Input.Keys.J, Input.Keys.K, Input.Keys.D, Input.Keys.UP, Input.Keys.DOWN}) tap(key);
        padConfirm = true; frame();
        assertEquals("TALE", state());
        assertEquals(x, player().position.x);
        assertEquals(y, player().position.y);
        assertFalse(player().isSwinging());
        assertDoesNotThrow(() -> { game.pause(); frames(SETTLE_FRAMES); game.resume(); frames(SETTLE_FRAMES); game.pause(); game.pause(); game.resume(); frame(); });
        assertEquals("TALE", state(), "a reader open when the player leaves is open when they come back");
        assertFalse(running());
    }

    // ---- the lore pages (#777, D199) ----

    private ArtifactInventory artifacts() throws Exception { return (ArtifactInventory) get("artifacts"); }
    private int pagesRead() throws Exception { return (int) get("pagesRead"); }
    private MenuItem taleItem() throws Exception { return pauseMenu().items.get(TALE_ROW); }
    private void collectPage(int page) throws Exception { artifacts().collectPage("forest-1", new RoomObject("forest-1-mob", 9000 + page), page); }
    private void pause() throws Exception { game.togglePause(); frame(); assertEquals("PAUSED", state()); }

    @Test void aPageHeldShowsTheNewPageMarkAndFillsItsLeafAndReadingItClearsTheMark() throws Exception {
        startPlaying();
        assertTrue(taleItem().visible.getAsBoolean(), "the item is there before any page");
        assertFalse(taleItem().mark.getAsBoolean());
        collectPage(3);
        pause();
        assertTrue(taleItem().mark.getAsBoolean(), "a page held is new");
        for (int row : new int[]{RESUME_ROW, RESTART_ROW, EXIT_ROW}) assertFalse(pauseMenu().items.get(row).mark.getAsBoolean(), "only the tale's row carries the mark");
        openFromMenu();
        assertEquals(SPREADS, tale().spreadCount());
        assertEquals(PAGES_SPREAD + 1, tale().spread(), "it opens on the spread of the new page: page 3 is the left leaf of the ninth spread");
        assertTrue(tale().leafHeld(PAGES_SPREAD + 1, 0), "page 3 fills its leaf");
        assertFalse(tale().leafHeld(PAGES_SPREAD + 1, 1), "page 4 is still torn out");
        assertEquals(0b100, pagesRead(), "it is on show, so it is read");
        assertEquals(0, mask(), "a page held never enters the run's told spreads: it is the inventory's");
        harness.held.clear();
        frame();
        press(Input.Keys.ESCAPE);
        assertEquals("PAUSED", state());
        assertFalse(taleItem().mark.getAsBoolean(), "reading cleared the mark and it stays cleared");
        assertTrue(taleItem().visible.getAsBoolean());
    }

    @Test void pagesSevenAndEightLieBetweenTheOthersInTheOrderOfTheTale() throws Exception {
        pauseWithTale(TaleSpreads.OPENING_MASK);
        collectPage(8);
        collectPage(7);
        assertTrue(taleItem().mark.getAsBoolean(), "a page found is new");
        openFromMenu();
        assertEquals(PAGES_SPREAD + 2, tale().spread(), "page 7 is the first unread in the order of the tale: the tenth spread");
        assertTrue(tale().leafHeld(PAGES_SPREAD + 2, 0), "page 7: left leaf of the tenth spread, before page 5");
        assertFalse(tale().leafHeld(PAGES_SPREAD + 2, 1));
        assertTrue(tale().leafHeld(PAGES_SPREAD + 3, 0), "page 8: left leaf of the eleventh spread, before page 6");
        assertFalse(tale().leafHeld(PAGES_SPREAD + 3, 1));
        assertEquals(0b01000000, pagesRead(), "page 7 on show");
        tale().next(); frame();
        assertEquals(0b11000000, pagesRead(), "page 8 shown");
        assertFalse(taleItem().mark.getAsBoolean());
    }

    @Test void pagesSitOnTheirFixedLeavesWhateverOrderTheyWereFoundAndEachPageIsReadWhenItsSpreadShows() throws Exception {
        pauseWithTale(TaleSpreads.OPENING_MASK);
        collectPage(5);
        collectPage(1); // found second, but its leaf comes first in the book
        assertTrue(taleItem().mark.getAsBoolean());
        openFromMenu();
        assertEquals(SPREADS, tale().spreadCount(), "the whole book, whatever was found");
        assertEquals(PAGES_SPREAD, tale().spread(), "it opens on the first unread page in the order of the tale: page 1");
        assertTrue(tale().leafHeld(PAGES_SPREAD, 0), "page 1: left leaf of the eighth spread");
        assertFalse(tale().leafHeld(PAGES_SPREAD, 1), "page 2 is torn out");
        assertTrue(tale().leafHeld(PAGES_SPREAD + 2, 1), "page 5: right leaf of the tenth spread, after page 7 (#995)");
        assertFalse(tale().leafHeld(PAGES_SPREAD + 2, 0), "page 7 is torn out");
        assertEquals(0b00001, pagesRead(), "page 1 on show");
        assertTrue(taleItem().mark.getAsBoolean(), "page 5 is still unread");
        tale().next(); tale().next(); frame();
        assertEquals(0b10001, pagesRead(), "page 5 shown");
        assertFalse(taleItem().mark.getAsBoolean(), "every page held has been shown");
        collectPage(2);
        assertTrue(taleItem().mark.getAsBoolean(), "a page found later is new again");
    }

    // ---- the reader remembers where it was left (D200) ----

    @Test void theReaderReopensOnTheSpreadItWasLeftOnWhileNoPageIsUnread() throws Exception {
        pauseWithTale(TaleSpreads.OPENING_MASK);
        openFromMenu();
        assertEquals(0, tale().spread(), "the first visit: the first spread");
        harness.held.clear();
        for (int i = 0; i < 3; i++) tap(Input.Keys.RIGHT);
        assertEquals(3, tale().spread());
        tap(Input.Keys.ESCAPE);
        assertEquals("PAUSED", state());
        harness.held.clear();
        frame();
        openFromMenu();
        assertEquals(3, tale().spread(), "left on spread 3, closed, reopened: spread 3");
        harness.held.clear();
        tap(Input.Keys.LEFT);
        tap(Input.Keys.ESCAPE);
        harness.held.clear();
        frame();
        openFromMenu();
        assertEquals(2, tale().spread(), "and it follows the last place, not the first one");
    }

    @Test void aNewUnreadPageWinsOverTheSpreadLeftOn() throws Exception {
        pauseWithTale(TaleSpreads.OPENING_MASK);
        openFromMenu();
        harness.held.clear();
        tap(Input.Keys.RIGHT);
        tap(Input.Keys.ESCAPE);
        harness.held.clear();
        frame();
        collectPage(6); // found while the player was out of the book
        assertTrue(taleItem().mark.getAsBoolean());
        openFromMenu();
        assertEquals(PAGES_SPREAD + 3, tale().spread(), "page 6 is the right leaf of the eleventh spread (after page 8): the fresh find, not spread 1");
        assertTrue(tale().leafHeld(PAGES_SPREAD + 3, 1));
        assertFalse(taleItem().mark.getAsBoolean());
        harness.held.clear();
        tap(Input.Keys.LEFT);
        tap(Input.Keys.ESCAPE);
        harness.held.clear();
        frame();
        openFromMenu();
        assertEquals(PAGES_SPREAD + 2, tale().spread(), "read now: where the player left it");
    }

    @Test void aNewGameAndAReleasedGameStartTheReaderOnTheFirstSpreadAgain() throws Exception {
        pauseWithTale(TaleSpreads.OPENING_MASK);
        openFromMenu();
        harness.held.clear();
        for (int i = 0; i < 4; i++) tap(Input.Keys.RIGHT);
        tap(Input.Keys.ESCAPE);
        assertEquals(4, get("taleSpread"));
        harness.held.clear();
        frame();
        call("exitToMainMenu");
        assertEquals(0, get("taleSpread"), "a released game forgets it");
        startPlaying();
        pause();
        openFromMenu();
        assertEquals(0, tale().spread());
        harness.held.clear();
        tap(Input.Keys.RIGHT);
        tap(Input.Keys.ESCAPE);
        assertEquals(1, get("taleSpread"));
        call("exitToMainMenu");
        call("newGame");
        assertEquals(0, get("taleSpread"), "New Game too");
    }

    @Test void aPageLostWithItsRoomLeavesTheBookAndTheMarkAndASecuredPageStays() throws Exception {
        startPlaying();
        collectPage(4);
        pause();
        assertTrue(taleItem().mark.getAsBoolean());
        artifacts().resetRoom(); // a death before a checkpoint (D26): Level.resetCurrentRoom does exactly this
        assertEquals(0, artifacts().pagesMask());
        assertTrue(taleItem().visible.getAsBoolean(), "the item stays: the leaf is torn out again");
        assertFalse(taleItem().mark.getAsBoolean());
        collectPage(4);
        artifacts().keepRoom(); // a checkpoint
        collectPage(6);
        artifacts().resetRoom();
        assertEquals(0b001000, artifacts().pagesMask(), "the secured page survives the later death");
        assertTrue(taleItem().visible.getAsBoolean());
        assertTrue(taleItem().mark.getAsBoolean(), "it was never read");
    }

    @Test void theLevelSaveCarriesThePagesHeldAndReadAndContinueBringsThemBackSecured() throws Exception {
        startPlaying();
        set("taleMask", TaleSpreads.OPENING_MASK);
        collectPage(2);
        collectPage(4);
        artifacts().keepRoom();
        collectPage(6); // provisional: the level's end secures it like a checkpoint
        set("pagesRead", 0b000010);
        set("currentLevelIndex", LEVEL);
        game.loadNextLevel();
        int saved = progress.taleMask();
        assertEquals(0b101010, TaleSpreads.pagesOf(saved), "pages 2, 4 and 6");
        assertEquals(TaleSpreads.OPENING_MASK, saved & ~TaleSpreads.PAGES_MASK);
        assertEquals(0b000010, progress.pagesRead());
        call("exitToMainMenu");
        assertEquals(0, artifacts().pagesMask(), "leaving the run drops the inventory");
        set("taleMask", 0);
        set("pagesRead", 0);
        call("continueGame");
        assertEquals(TaleSpreads.OPENING_MASK | CHAPTER_BIT | HEARD, mask(), "the run's own spreads are the save's, without the pages, and the chapter its flag says was told (absent: told)");
        assertEquals(0b101010, artifacts().pagesMask());
        assertEquals(0b101010, artifacts().securedPagesMask());
        assertEquals(0b000010, pagesRead(), "the page that was read stays read");
        finishLoading();
        frames(SETTLE_FRAMES);
        assertEquals(0b101010, artifacts().pagesMask(), "the level start does not empty them");
        pause();
        assertTrue(taleItem().mark.getAsBoolean(), "pages 4 and 6 are still new");
        openFromMenu();
        assertEquals(SPREADS, tale().spreadCount(), "the whole book");
        assertEquals(PAGES_SPREAD + 1, tale().spread(), "opens on the first page held and unread: page 4");
        assertTrue(tale().leafHeld(PAGES_SPREAD, 1) && tale().leafHeld(PAGES_SPREAD + 1, 1) && tale().leafHeld(PAGES_SPREAD + 3, 1), "pages 2, 4 and 6 are the right leaves");
        assertFalse(tale().leafHeld(PAGES_SPREAD, 0), "page 1 is torn out");
    }

    @Test void continueFromASaveWithoutPagesHoldsNoneAndShowsNoMark() throws Exception {
        progress.setChapterTold(ChapterSeam.FOREST, false); // a run still in the forest: only the opening is told
        progress.save(1, TaleSpreads.OPENING_MASK);
        call("continueGame");
        finishLoading();
        frames(SETTLE_FRAMES);
        assertEquals(0, artifacts().pagesMask());
        pause();
        assertFalse(taleItem().mark.getAsBoolean());
        assertEquals(TaleSpreads.OPENING_MASK | HEARD, mask());
    }

    @Test void aNewGameStartsWithNoPageAndNoReadMarkAndRemovesTheSavedOnes() throws Exception {
        progress.save(1, TaleSpreads.OPENING_MASK | TaleSpreads.PAGES_MASK, TaleSpreads.ALL_PAGES);
        call("continueGame");
        assertEquals(TaleSpreads.ALL_PAGES, artifacts().pagesMask());
        call("exitToMainMenu");
        call("newGame");
        assertEquals(0, pagesRead());
        assertEquals(0, mask());
        assertFalse(progress.exists());
        assertFalse(prefs.contains(Settings.KEY_TALE_UNLOCKED));
        assertFalse(prefs.contains(Settings.KEY_PAGES_READ));
        load(LEVEL, true);
        assertEquals(0, artifacts().pagesMask(), "the new run's inventory is empty");
    }

    // ---- the forest chapter in the book (D200, #821) ----

    /** Reads the open story to its end the way a player does: wait out the fade, then Escape and wait out the fade away. */
    private void leaveStory() throws Exception {
        Method story = KimeriaGame.class.getDeclaredMethod("updateStory", float.class); story.setAccessible(true);
        story.invoke(game, LONG_ENOUGH);
        harness.held.add(Input.Keys.ESCAPE); harness.pressed.add(Input.Keys.ESCAPE);
        story.invoke(game, 0f);
        harness.held.clear(); harness.pressed.clear();
        story.invoke(game, LONG_ENOUGH);
    }

    /** A New Game run in forest-1 (flag false, nothing told) whose exit has just been reached: the chapter spread is on screen. */
    private void reachTheForestSeam() throws Exception {
        load(LEVEL, true);
        finishLoading();
        frames(SETTLE_FRAMES);
        assertFalse(progress.chapterTold(ChapterSeam.FOREST), "a New Game run has not told it");
        assertEquals(0, mask());
        while (!"forest-1-tree".equals(((Level) get("level")).currentRoomName())) {
            call("enterNextRoom");
            if (get("healer") instanceof HealerDialogue) chooseContinue();
        }
        assertEquals("INTRO", state());
    }

    /** Hears out a short tale of the healer's on the way to the chapter's room. */
    private void chooseContinue() throws Exception {
        Method choose = KimeriaGame.class.getDeclaredMethod("chooseHealer", HealerDialogue.Choice.class);
        choose.setAccessible(true);
        choose.invoke(game, HealerDialogue.Choice.CONTINUE);
    }

    @Test void theChapterIsTornOutOfTheBookUntilTheRunHasToldIt() throws Exception {
        load(LEVEL, true);
        finishLoading();
        frames(SETTLE_FRAMES);
        set("taleMask", TaleSpreads.OPENING_MASK);
        pause();
        openFromMenu();
        harness.held.clear();
        for (int i = 0; i < CHAPTER_SPREAD; i++) tap(Input.Keys.RIGHT);
        assertEquals(CHAPTER_SPREAD, tale().spread());
        assertFalse(tale().leafHeld(CHAPTER_SPREAD, 0), "both leaves of the forest chapter are torn out before the run has told it");
        assertFalse(tale().leafHeld(CHAPTER_SPREAD, 1));
        assertNull(tale().pages(CHAPTER_SPREAD, 0), "with no text");
    }

    /** The page numbers of the story on screen, as written (#920). */
    private String storyNumbers() throws Exception {
        Field field = IntroScreen.class.getDeclaredField("numbers");
        field.setAccessible(true);
        StringBuilder text = new StringBuilder();
        for (BitmapFontCache block : (BitmapFontCache[]) field.get(get("intro"))) {
            for (GlyphLayout layout : block.getLayouts())
                for (GlyphLayout.GlyphRun run : layout.runs)
                    for (BitmapFont.Glyph glyph : run.glyphs) text.append((char) glyph.id);
            text.append(' ');
        }
        return text.toString().trim();
    }

    @Test void theOpeningAndTheSeamNumberTheirLeavesAsTheBookDoes() throws Exception {
        reachTheForestSeam();
        assertEquals("25/34 26/34", storyNumbers());
        call("newGame");
        assertEquals("1/34 2/34 3/34 4/34", storyNumbers());
    }

    @Test void theSeamTellsTheChapterIntoTheBookWithoutTellingTheOpeningAndTheSaveCarriesIt() throws Exception {
        reachTheForestSeam();
        assertEquals(CHAPTER_BIT, mask() & ~(TaleSpreads.bit(TaleSpreads.WITCH) | TaleSpreads.bit(TaleSpreads.FIRE)), "the chapter's bit, and only it: the book at a seam is not the opening, whatever its page count (D200)");
        assertTrue(progress.chapterTold(ChapterSeam.FOREST));
        leaveStory(); // skipped at once: told the moment it opens
        assertEquals("PLAYING", state());
        assertEquals(CHAPTER_BIT, mask() & ~(TaleSpreads.bit(TaleSpreads.WITCH) | TaleSpreads.bit(TaleSpreads.FIRE)), "reading or skipping the spread leaves the book as it is");
        assertEquals(0, TaleSpreads.pagesOf(mask()));
        frames(SETTLE_FRAMES);
        pause();
        assertFalse(taleItem().mark.getAsBoolean(), "the chapter is never an unread item");
        openFromMenu();
        assertEquals(0, tale().spread(), "told, not news: the reader opens on the first spread");
        harness.held.clear();
        for (int i = 0; i < CHAPTER_SPREAD; i++) tap(Input.Keys.RIGHT);
        assertTrue(tale().leafHeld(CHAPTER_SPREAD, 0) && tale().leafHeld(CHAPTER_SPREAD, 1), "both leaves of the chapter are held");
        assertEquals(0, pagesRead(), "opening it in the reader marks nothing");
        assertEquals(0, tale().pagesShown());
        assertFalse(taleItem().mark.getAsBoolean());
        tap(Input.Keys.ESCAPE);
        assertEquals(CHAPTER_SPREAD, get("taleSpread"), "left on it: the last spread viewed");
        harness.held.clear();
        frame();
        openFromMenu();
        assertEquals(CHAPTER_SPREAD, tale().spread(), "reopened where it was left, still no news");
    }

    @Test void continueKeepsTheChapterFromItsFlagEvenWhenTheSavedMaskPredatesIt() throws Exception {
        // A run that told the chapter before the book listed it: flag true, no bit in the saved mask (a level save written before the seam opened).
        progress.setChapterTold(ChapterSeam.FOREST, true);
        progress.save(2, TaleSpreads.OPENING_MASK);
        assertEquals(TaleSpreads.OPENING_MASK, progress.taleMask(), "the saved mask has no chapter bit");
        set("taleMask", 0);
        call("continueGame");
        assertEquals(TaleSpreads.OPENING_MASK | CHAPTER_BIT | HEARD, mask(), "derived from the flag when restoring: no migration step");
        finishLoading();
        frames(SETTLE_FRAMES);
        pause();
        openFromMenu();
        harness.held.clear();
        for (int i = 0; i < CHAPTER_SPREAD; i++) tap(Input.Keys.RIGHT);
        assertTrue(tale().leafHeld(CHAPTER_SPREAD, 0) && tale().leafHeld(CHAPTER_SPREAD, 1), "held after loading");
        assertFalse(taleItem().mark.getAsBoolean());
    }

    @Test void aRunThatHasNotToldTheChapterContinuesWithItTornAndTheBitInASaveAloneIsKept() throws Exception {
        progress.setChapterTold(ChapterSeam.FOREST, false);
        progress.save(1, TaleSpreads.OPENING_MASK);
        call("continueGame");
        assertEquals(TaleSpreads.OPENING_MASK | HEARD, mask(), "flag false: not held");
        call("exitToMainMenu");
        progress.save(2, TaleSpreads.OPENING_MASK | CHAPTER_BIT);
        progress.setChapterTold(ChapterSeam.FOREST, true);
        call("continueGame");
        assertEquals(TaleSpreads.OPENING_MASK | CHAPTER_BIT | HEARD, mask(), "the saved bit and the flag agree: held");
    }

    @Test void aNewGameTearsTheChapterOutAgainAndTheSaveAtTheSeamAlreadyCarriesItsBit() throws Exception {
        progress.setChapterTold(ChapterSeam.FOREST, true);
        progress.save(2, TaleSpreads.OPENING_MASK | CHAPTER_BIT);
        call("newGame");
        assertEquals(0, mask(), "New Game clears it");
        assertFalse(prefs.contains(Settings.KEY_TALE_UNLOCKED));
        reachTheForestSeam();
        leaveStory();
        game.loadNextLevel();
        assertEquals(CHAPTER_BIT, progress.taleMask() & CHAPTER_BIT, "the level save written at the exit carries the chapter's bit");
        assertEquals(2, progress.nextLevelIndex());
        call("exitToMainMenu");
        set("taleMask", 0);
        call("continueGame");
        assertEquals(CHAPTER_BIT, mask() & CHAPTER_BIT, "Continue keeps it");
    }
}
