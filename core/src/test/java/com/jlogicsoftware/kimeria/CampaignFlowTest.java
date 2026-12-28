package com.jlogicsoftware.kimeria;

import com.badlogic.gdx.*;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.backends.headless.HeadlessFiles;
import com.badlogic.gdx.backends.headless.HeadlessPreferences;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.jlogicsoftware.kimeria.localization.Language;
import com.jlogicsoftware.kimeria.localization.Msg;
import com.jlogicsoftware.kimeria.testsupport.MetricsFont;
import com.jlogicsoftware.kimeria.ui.BookPage;
import com.jlogicsoftware.kimeria.ui.HealerDialogue;
import com.jlogicsoftware.kimeria.ui.IntroScreen;
import com.jlogicsoftware.kimeria.ui.Menu;
import com.jlogicsoftware.kimeria.ui.Overlay;
import com.jlogicsoftware.kimeria.ui.TaleSpreads;
import com.jlogicsoftware.kimeria.world.Level;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;

import java.lang.reflect.Proxy;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class CampaignFlowTest {
    @TempDir Path directory;
    private final Set<Integer> held = new HashSet<>();
    private Input oldInput;
    private Files oldFiles;
    private Application oldApp;
    private KimeriaGame game;
    private SavedProgress progress;
    private HeadlessPreferences prefs;
    private float musicVolume;
    private int musicStarts, musicStops;

    private boolean touching, justTouched;
    private float touchX, touchY;

    private void set(String name, Object value) throws Exception {
        var field = KimeriaGame.class.getDeclaredField(name); field.setAccessible(true); field.set(game, value);
    }
    private Object get(String name) throws Exception {
        var field = KimeriaGame.class.getDeclaredField(name); field.setAccessible(true); return field.get(game);
    }
    private void call(String name) throws Exception {
        var method = KimeriaGame.class.getDeclaredMethod(name); method.setAccessible(true); method.invoke(game);
    }
    private void update(float dt) throws Exception {
        var method = KimeriaGame.class.getDeclaredMethod("updateStory", float.class);
        method.setAccessible(true); method.invoke(game, dt);
    }
    /** A fresh press of one key: down for one update, then released. */
    private void press(int key) throws Exception { held.add(key); update(0f); held.remove(key); update(0f); }
    /** A finger goes down at (x, y) for one update, then lifts. */
    private void tap(float x, float y) throws Exception {
        touching = true; justTouched = true; touchX = x; touchY = y;
        update(0f);
        touching = false; justTouched = false;
        update(0f);
    }
    /** Turns pages with real presses (each after the input lock) until the story starts fading out; returns the pages turned. */
    private int turnEveryPage() throws Exception {
        IntroScreen story = (IntroScreen) get("intro");
        int pages = 0;
        while (story.state() == IntroScreen.State.READING && pages < 30) {
            update(IntroScreen.INPUT_LOCK_SECONDS + .01f);
            if (story.phase() == IntroScreen.Phase.REVEAL) { press(Input.Keys.K); update(IntroScreen.INPUT_LOCK_SECONDS + .01f); }
            press(Input.Keys.K); pages++;
            if (story.state() == IntroScreen.State.READING) update(IntroScreen.PAGE_TURN_SECONDS + .01f);
        }
        assertTrue(pages < 30, "the story must end after its last page");
        return pages;
    }
    /** The opening, read to the end: fade in, every page, fade out. */
    private void finishStory() throws Exception { update(2); turnEveryPage(); update(1); }
    private String state() throws Exception { return get("uiState").toString(); }
    /** The map that follows a finished level (D318), left the way it leaves itself. */
    private void leaveMap() throws Exception { assertEquals("MAP", state()); call("closeMap"); }
    /** One frame of the map with a fresh reading of the input. */
    private void map(float dt) throws Exception {
        var method = KimeriaGame.class.getDeclaredMethod("updateMap", float.class);
        method.setAccessible(true); method.invoke(game, dt);
    }
    private Level level() throws Exception { return (Level) get("level"); }
    /** Walks on room by room to the one that tells a chapter, hearing out the healer's short tales on the way. */
    private void walkToChapterRoom(String room) throws Exception {
        while (!room.equals(level().currentRoomName())) {
            assertTrue(level().hasNextRoom(), "no room " + room + " ahead");
            call("enterNextRoom");
            if ("HEALER".equals(state())) finishScripted();
        }
    }
    /** The chapter's room, by the seam's level. */
    private static String chapterRoom(ChapterSeam seam) {
        return seam == ChapterSeam.FOREST ? "forest-1-tree" : seam == ChapterSeam.WOLVES ? "forest-swing" : "forest-wolfrun";
    }
    private void loadLevelAndPlay() throws Exception { call("loadLevel"); call("beginLevelPlay"); }

    @BeforeEach void setup() throws Exception {
        oldInput = Gdx.input; oldFiles = Gdx.files; oldApp = Gdx.app;
        GdxNativesLoader.load(); Gdx.files = new HeadlessFiles();
        Gdx.input = (Input) Proxy.newProxyInstance(Input.class.getClassLoader(), new Class[]{Input.class},
            (p, m, a) -> switch (m.getName()) {
                case "isKeyPressed" -> held.contains((int) a[0]);
            case "isKeyJustPressed" -> (int) a[0] == Input.Keys.BACK && held.contains(Input.Keys.BACK);
                case "isTouched" -> touching && (a == null || (int) a[0] == 0);
                case "justTouched" -> justTouched;
                case "getX" -> (int) touchX;
                case "getY" -> (int) touchY;
                default -> m.getReturnType() == boolean.class ? false : m.getReturnType() == int.class ? 0 : null;
            });
        Gdx.app = (Application) Proxy.newProxyInstance(Application.class.getClassLoader(), new Class[]{Application.class},
            (p, m, a) -> m.getName().equals("getType") ? Application.ApplicationType.HeadlessDesktop : null);
        game = new KimeriaGame();
        Assets assets = new Assets() {
            @Override public TextureRegion region(String path, float x, float y, float w, float h) { return new TextureRegion(); }
            @Override public BitmapFont font(int size) { return null; }
        };
        set("assets", assets);
        set("touchControls", new com.jlogicsoftware.kimeria.ui.TouchControls(assets, game,
            new com.badlogic.gdx.utils.viewport.Viewport() { @Override public com.badlogic.gdx.math.Vector2 unproject(com.badlogic.gdx.math.Vector2 v) { return v; } },
            640, 360, true));
        set("overlay", new Overlay(assets, 640, 360, null) {
            @Override public float storyHeight(String text, float width) { return 100; }
            @Override public com.badlogic.gdx.graphics.g2d.BitmapFontCache storyBlock(String text, float x, float y, float width) { return null; }
            @Override public com.badlogic.gdx.graphics.g2d.BitmapFontCache pageNumberBlock(int leaf, boolean torn) { return null; }
            // the words of the ending's last page and closed book (#904): nothing is drawn here
            @Override public com.badlogic.gdx.graphics.g2d.BitmapFontCache textBlock(String text, float x, float y, float width, int align,
                                                                                     com.badlogic.gdx.graphics.Color color) { return null; }
            @Override public com.badlogic.gdx.graphics.g2d.BitmapFontCache headingBlock(String text, float x, float y, float width,
                                                                                        com.badlogic.gdx.graphics.Color color) { return null; }
        });
        set("uiViewport", new com.badlogic.gdx.utils.viewport.Viewport() { @Override public com.badlogic.gdx.math.Vector2 unproject(com.badlogic.gdx.math.Vector2 v) { return v; } });
        set("introMusic", Proxy.newProxyInstance(Music.class.getClassLoader(), new Class[]{Music.class}, (p, m, a) -> {
            switch (m.getName()) {
                case "setVolume" -> musicVolume = (float) a[0];
                case "play" -> musicStarts++;
                case "stop" -> musicStops++;
            }
            return null;
        }));
        set("playSounds", true);
        prefs = new HeadlessPreferences(new FileHandle(directory.resolve("settings.xml").toFile()));
        prefs.putString(Settings.KEY_LANGUAGE, Language.UKRAINIAN.name());
        prefs.putBoolean(Settings.KEY_LEFT_HANDED, true); prefs.flush();
        progress = new SavedProgress(prefs, KimeriaGame.levelNames().size()); set("savedProgress", progress); call("buildMenus");
    }

    @AfterEach void restore() { Gdx.input = oldInput; Gdx.files = oldFiles; Gdx.app = oldApp; }

    @Test void languageMenuChangesEveryLabelImmediatelyAndPersistsAllFiveChoices() throws Exception {
        set("settings", new Settings(prefs));
        set("language", Language.ENGLISH);
        Menu options = (Menu) get("optionsMenu");
        Language expected = Language.ENGLISH;
        for (int i = 0; i < Language.values().length; i++) {
            assertEquals(Msg.LANGUAGE_LABEL.t(expected) + ": " + expected.nativeName(), options.items.get(0).label.get());
            assertEquals(Msg.OPTIONS.t(expected), options.titleText());
            options.items.get(0).action.run();
            expected = expected.next();
            assertEquals(expected, get("language"));
            assertEquals(expected, new Settings(prefs).get(Settings.LANGUAGE));
            assertEquals(Msg.NEW_GAME.t(expected), ((Menu) get("mainMenu")).items.get(1).label.get());
        }
        assertEquals(Language.ENGLISH, expected);
    }

    private HealerDialogue healer() throws Exception { return (HealerDialogue) get("healer"); }
    /** Presses through the open scripted dialogue (reveal, then advance, per line) and applies CONTINUE once. */
    private void finishScripted() throws Exception {
        HealerDialogue dialogue = healer();
        Language language = (Language) get("language");
        HealerDialogue.Choice result = null;
        for (int press = 0; press < 40 && result == null; press++) result = dialogue.advance(language);
        assertEquals(HealerDialogue.Choice.CONTINUE, result);
        var method = KimeriaGame.class.getDeclaredMethod("chooseHealer", HealerDialogue.Choice.class);
        method.setAccessible(true); method.invoke(game, result);
    }
    private void startNewGameOnTutorial() throws Exception {
        call("newGame"); finishStory();
        assertEquals("LOADING", state()); assertEquals(0, get("currentLevelIndex"));
        call("loadLevel"); call("beginLevelPlay");
    }

    @Test void newGameOpensTheStartTaleOnceAndFinishingItReturnsControl() throws Exception {
        startNewGameOnTutorial();
        assertEquals("HEALER", state()); assertFalse(game.isGameStarted());
        assertEquals(HealerDialogue.Kind.TALE_FAIRY, healer().kind());
        finishScripted();
        assertNull(get("healer")); assertEquals("PLAYING", state()); assertTrue(game.isGameStarted());
        assertFalse((boolean) get("tutorialIntroPending"));
    }

    @Test void startTaleNeverRepeatsOnRestartLevelDeathOrAnotherLoadOfTheSameRun() throws Exception {
        startNewGameOnTutorial(); finishScripted();
        game.resetRoom(); // death
        call("restartLevel"); assertEquals("LOADING", state());
        call("loadLevel"); call("beginLevelPlay");
        assertEquals("PLAYING", state()); assertNull(get("healer"));
        // Restart Level pressed while the tale is still open also consumes it.
        call("newGame"); finishStory();
        call("loadLevel"); call("beginLevelPlay"); assertEquals("HEALER", state());
        call("restartLevel"); call("loadLevel"); call("beginLevelPlay");
        assertEquals("PLAYING", state()); assertNull(get("healer"));
    }

    @Test void continueNeverReplaysTheStartTaleAndALegacySaveIsNoSave() throws Exception {
        progress.save(1); call("continueGame");
        assertEquals(1, get("currentLevelIndex")); assertFalse((boolean) get("tutorialIntroPending"));
        // A save written before forest-0 existed carries no order key: it is dropped (D286), and Continue, which the menu hides, starts nothing.
        HeadlessPreferences legacy = new HeadlessPreferences(new FileHandle(directory.resolve("legacy.xml").toFile()));
        legacy.putInteger(Settings.KEY_NEXT_LEVEL, 0); legacy.flush();
        SavedProgress old = new SavedProgress(legacy, 3);
        assertFalse(old.exists());
        set("savedProgress", old); call("continueGame");
        assertEquals(1, get("currentLevelIndex")); assertFalse((boolean) get("tutorialIntroPending"));
        // Even a hypothetical save pointing at forest-0 is a continuation, not a new game.
        progress.save(0); set("savedProgress", progress); call("continueGame");
        assertEquals(0, get("currentLevelIndex")); assertFalse((boolean) get("tutorialIntroPending"));
    }

    @Test void endTaleOpensOnceBeforeForestOneAndSavesOnlyAfterItFinishes() throws Exception {
        startNewGameOnTutorial(); finishScripted();
        game.loadNextLevel();
        assertEquals("HEALER", state()); assertEquals(HealerDialogue.Kind.TUTORIAL_END, healer().kind());
        assertFalse(game.isGameStarted()); assertEquals(0, progress.nextLevelIndex(), "The level is not completed while the farewell is open");
        HealerDialogue open = healer();
        game.loadNextLevel(); assertSame(open, healer(), "Repeated Checkpoint callbacks cannot restart or finish it");
        assertEquals("HEALER", state());
        finishScripted();
        assertEquals("MAP", state()); assertEquals(1, progress.nextLevelIndex(), "the save is written before the map opens");
        leaveMap();
        assertEquals("LOADING", state()); assertEquals(1, get("currentLevelIndex"));
        assertEquals(1, progress.nextLevelIndex());
    }

    @Test void restartingDuringTheEndTaleReplaysTheFarewellButNeverTheStartTale() throws Exception {
        startNewGameOnTutorial(); finishScripted();
        game.loadNextLevel(); assertEquals("HEALER", state());
        call("restartLevel"); call("loadLevel"); call("beginLevelPlay");
        assertEquals("PLAYING", state()); assertNull(get("healer"), "the start tale stays one-shot");
        game.resetRoom(); // a retry never reopens anything
        assertEquals("PLAYING", state());
        game.loadNextLevel(); // finishing the tutorial again: the farewell was not lost
        assertEquals("HEALER", state()); assertEquals(HealerDialogue.Kind.TUTORIAL_END, healer().kind());
        assertEquals(0, progress.nextLevelIndex());
        finishScripted();
        leaveMap();
        assertEquals("LOADING", state()); assertEquals(1, get("currentLevelIndex"));
        assertEquals(1, progress.nextLevelIndex());
    }

    @Test void otherLevelsNeverOpenTheFarewell() throws Exception {
        startNewGameOnTutorial(); finishScripted(); game.loadNextLevel(); finishScripted(); leaveMap();
        call("loadLevel"); // forest-1 loads headless since its sky went (#430)
        assertEquals("forest-1", level().name);
        game.loadNextLevel(); // no healer and no book at an exit: the map (D318)
        assertEquals("MAP", state()); assertEquals(2, get("currentLevelIndex")); assertNull(get("healer"));
        leaveMap(); assertEquals("LOADING", state());
        call("loadLevel"); // forest-2: no healer at its exit either
        assertEquals("forest-2", level().name);
        game.loadNextLevel();
        assertEquals("MAP", state()); assertNull(get("healer"));
    }

    /** A New Game run that has finished forest-0 and sits in forest-1, loaded and playing. */
    private void startNewGameOnForestOne() throws Exception {
        startNewGameOnTutorial(); finishScripted(); game.loadNextLevel(); finishScripted(); leaveMap();
        loadLevelAndPlay();
        assertEquals("forest-1", level().name);
    }

    private boolean held(int entry) throws Exception { return TaleSpreads.told((int) get("taleMask"), entry); }

    /** #1227, D328: a piece of the healer's is a page of the book from the moment its scene opens, read or skipped, and stays one after Continue. */
    @Test void whatTheHealerTellsIsInTheBookFromTheMomentItOpensAndAfterContinue() throws Exception {
        startNewGameOnTutorial();
        assertEquals(HealerDialogue.Kind.TALE_FAIRY, healer().kind());
        assertTrue(held(TaleSpreads.FAIRY), "held while it is still being told");
        assertFalse(held(TaleSpreads.FAREWELL) || held(TaleSpreads.THREAD) || held(TaleSpreads.WITCH));
        finishScripted(); game.loadNextLevel();
        assertTrue(held(TaleSpreads.FAREWELL)); finishScripted(); leaveMap();
        loadLevelAndPlay();
        walkToChapterRoom("forest-1-tree");
        finishStory();
        assertTrue(held(TaleSpreads.WITCH) && held(TaleSpreads.FIRE), "both were told on the way");
        var open = KimeriaGame.class.getDeclaredMethod("openScriptedHealer", HealerDialogue.class); open.setAccessible(true);
        open.invoke(game, HealerDialogue.firstDeath());
        progress.setFirstDeathTold(true); // as the reset of a first death does beside it
        assertTrue(held(TaleSpreads.THREAD) && !held(TaleSpreads.THREAD_BOSS));
        int told = (int) get("taleMask") & TaleSpreads.HEALER_MASK;
        assertEquals(told, progress.taleMask() & TaleSpreads.HEALER_MASK, "the save knows each at once, with no scene finished");
        call("exitToMainMenu"); call("continueGame");
        assertEquals(told, (int) get("taleMask") & TaleSpreads.HEALER_MASK, "Continue brings back these and no other: the dens and the tablet stay torn");
    }

    /** #1227: a thread tied before the boss is the thread's page with the words heard there, and Continue does not turn them into the first death's. */
    @Test void theThreadTiedBeforeTheBossStaysThatOneAfterContinue() throws Exception {
        startNewGameOnForestOne();
        progress.addTold(TaleSpreads.bit(TaleSpreads.THREAD_BOSS));
        progress.setFirstDeathTold(true);
        call("exitToMainMenu"); call("continueGame");
        assertTrue(held(TaleSpreads.THREAD_BOSS));
        assertFalse(held(TaleSpreads.THREAD));
    }

    @Test void theChapterSpreadOpensOnEnteringItsRoomAndReturnsToTheSameRoom() throws Exception {
        startNewGameOnForestOne();
        assertFalse(progress.chapterTold(ChapterSeam.FOREST), "a New Game run has not heard it yet");
        int toldBefore = (int) get("taleMask");
        assertEquals(0, toldBefore & TaleSpreads.CHAPTERS_MASK, "the book's chapter is not held before its room");
        walkToChapterRoom("forest-1-tree");
        assertEquals("INTRO", state()); assertFalse(game.isGameStarted());
        Level kept = level();
        assertNotNull(kept, "the level waits behind the book");
        int coins = game.coinsCollected(), stock = ((RangedStock) get("rangedStock")).count();
        assertTrue(progress.chapterTold(ChapterSeam.FOREST), "saved the moment it opens, so Continue never repeats it");
        assertEquals(toldBefore | TaleSpreads.bit(TaleSpreads.FOREST_CHAPTER), (int) get("taleMask") & ~(TaleSpreads.bit(TaleSpreads.WITCH) | TaleSpreads.bit(TaleSpreads.FIRE)), "the book holds the chapter from the moment it opens (D200), beside the pieces told on the way");
        Language language = (Language) get("language");
        assertEquals(String.join("\n\n", Msg.CHAPTER_FOREST_LEAF_1.t(language), Msg.CHAPTER_FOREST_LEAF_2.t(language)), ((IntroScreen) get("intro")).text());
        assertEquals(2, ((IntroScreen) get("intro")).pages().pageCount(), "two leaves: one spread");
        finishStory();
        assertEquals("PLAYING", state()); assertTrue(game.isGameStarted());
        assertSame(kept, level()); assertEquals("forest-1-tree", level().currentRoomName());
        assertEquals(coins, game.coinsCollected()); assertEquals(stock, ((RangedStock) get("rangedStock")).count());
        game.loadNextLevel();
        assertEquals("MAP", state(), "the exit shows the map, and no second book");
        assertEquals(TaleSpreads.bit(TaleSpreads.FOREST_CHAPTER), progress.taleMask() & TaleSpreads.CHAPTERS_MASK, "the level save carries its bit");
    }

    /** Counts the calls that keep a held or queued press from jumping. */
    private static final class CountingPad extends com.jlogicsoftware.kimeria.input.GamepadInput {
        int suppressed;
        @Override public void suppressJumpUntilRelease() { suppressed++; super.suppressJumpUntilRelease(); }
    }

    @Test void thePressThatClosesTheChapterOrTheMapDoesNotJump() throws Exception {
        startNewGameOnForestOne();
        walkToChapterRoom("forest-1-tree");
        CountingPad pad = new CountingPad();
        set("gamepad", pad);
        var field = com.jlogicsoftware.kimeria.entity.player.Player.class.getDeclaredField("jumpBuffer");
        field.setAccessible(true);
        Object buffer = field.get(get("player"));
        var update = buffer.getClass().getDeclaredMethod("update", float.class, boolean.class, boolean.class, boolean.class);
        var pending = buffer.getClass().getDeclaredMethod("pending");
        update.setAccessible(true); pending.setAccessible(true);
        update.invoke(buffer, .01f, false, false, false);
        update.invoke(buffer, .01f, true, false, false); // a jump queued as the book opened
        assertEquals(true, pending.invoke(buffer));
        finishStory();
        assertEquals("PLAYING", state());
        assertEquals(false, pending.invoke(buffer), "the player's jump input is reset");
        assertEquals(1, pad.suppressed, "and the pad's jump waits for a release");
        game.loadNextLevel();
        pad.suppressed = 0;
        leaveMap();
        assertEquals(1, pad.suppressed, "nor does the press that leaves the map jump in the next level");
    }

    @Test void theChapterSpreadCanBeSkippedAndTheRoomIsPlayed() throws Exception {
        startNewGameOnForestOne();
        walkToChapterRoom("forest-1-tree");
        IntroScreen story = (IntroScreen) get("intro");
        update(2); update(IntroScreen.INPUT_LOCK_SECONDS + .01f); press(Input.Keys.ESCAPE);
        assertEquals(IntroScreen.State.FADE_OUT, story.state(), "Escape, Back, Start and the touch button leave it like the opening");
        update(2);
        assertEquals("PLAYING", state()); assertEquals("forest-1-tree", level().currentRoomName());
        assertTrue(progress.chapterTold(ChapterSeam.FOREST));
        assertNotEquals(0, (int) get("taleMask") & TaleSpreads.CHAPTERS_MASK, "skipped, it is still told: the book holds it");
    }

    @Test void theChapterSpreadNeverOpensOnARetryRestartLevelOrContinue() throws Exception {
        startNewGameOnForestOne();
        call("restartLevel"); loadLevelAndPlay();
        assertFalse(progress.chapterTold(ChapterSeam.FOREST), "Restart Level before the room leaves it untold");
        walkToChapterRoom("forest-1-tree"); assertEquals("INTRO", state()); finishStory();
        game.resetRoom(); // a death retry rebuilds the room and opens nothing
        assertEquals("PLAYING", state());
        call("restartLevel"); loadLevelAndPlay();
        walkToChapterRoom("forest-1-tree");
        assertEquals("PLAYING", state(), "told once per New Game");
        call("continueGame"); loadLevelAndPlay();
        assertEquals("PLAYING", state()); assertNull(get("intro"));
        // A New Game starts the run again and the spread is due once more.
        call("newGame"); finishStory();
        assertFalse(progress.chapterTold(ChapterSeam.FOREST));
    }

    @Test void exactlyOneRoomOfEachChapterLevelTellsItAndNoOtherRoomDoes() throws Exception {
        List<String> seams = new java.util.ArrayList<>(), rooms = new java.util.ArrayList<>();
        for (ChapterSeam seam : ChapterSeam.ALL) seams.add(seam.level);
        assertEquals(List.of("forest-1", "forest-2", "forest-3"), seams, "not in forest-0 nor in forest-4 (the victory and the ending)");
        for (String level : KimeriaGame.levelNames()) {
            List<String> names = new java.util.ArrayList<>();
            for (String line : Gdx.files.internal("tiles/" + level + ".level").readString("UTF-8").split("\n")) {
                if (!line.startsWith("room ")) continue;
                String name = line.substring("room ".length()).trim();
                if (Gdx.files.internal("tiles/forest/" + name + ".tmx").readString("UTF-8").contains("name=\"tale\" value=\"chapter\"")) names.add(name);
            }
            ChapterSeam seam = ChapterSeam.of(level);
            assertEquals(seam == null ? List.of() : List.of(chapterRoom(seam)), names, level);
        }
    }

    @Test void theWolvesAndOwlsSpreadsOpenOnceInTheirRooms() throws Exception {
        startNewGameOnForestOne();
        for (ChapterSeam seam : new ChapterSeam[]{ChapterSeam.WOLVES, ChapterSeam.OWLS}) {
            game.loadNextLevel(); leaveMap(); loadLevelAndPlay();
            assertEquals(seam.level, level().name);
            assertFalse(progress.chapterTold(seam), "a New Game run has not heard it yet");
            assertEquals(0, (int) get("taleMask") & TaleSpreads.bit(seam.entry), "nor does the book hold it");
            walkToChapterRoom(chapterRoom(seam));
            assertEquals("INTRO", state()); assertNotNull(level());
            assertTrue(progress.chapterTold(seam), "saved the moment it opens");
            assertEquals(String.join("\n\n", TaleSpreads.entryLeaves(seam.entry, (Language) get("language"))), ((IntroScreen) get("intro")).text());
            finishStory();
            assertEquals("PLAYING", state()); assertEquals(chapterRoom(seam), level().currentRoomName());
        }
    }

    /** A run that stands in or past a chapter's room with the chapter untold would never enter it: the exit tells it unseen (D318). */
    @Test void aLevelFinishedWithoutEnteringItsChapterRoomPutsTheChapterInTheBook() throws Exception {
        startNewGameOnForestOne();
        game.loadNextLevel();
        assertEquals("MAP", state()); assertNull(get("intro"), "no book opens at the exit");
        assertTrue(progress.chapterTold(ChapterSeam.FOREST));
        assertNotEquals(0, progress.taleMask() & TaleSpreads.bit(TaleSpreads.FOREST_CHAPTER), "held by the level save");
    }

    /** A save from before the two later spreads (no key): told only when the run is already past the seam (D293). */
    @Test void aSaveWithoutTheNewFlagsHearsOnlyTheSeamsStillAhead() throws Exception {
        for (int saved = 2; saved <= 4; saved++) {
            HeadlessPreferences legacy = new HeadlessPreferences(new FileHandle(directory.resolve("legacy-" + saved + ".xml").toFile()));
            legacy.putInteger(Settings.KEY_NEXT_LEVEL, saved); legacy.putInteger(Settings.KEY_LEVEL_ORDER, Settings.LEVEL_ORDER);
            legacy.putBoolean(Settings.KEY_FOREST_CHAPTER_TOLD, true); legacy.flush();
            SavedProgress old = new SavedProgress(legacy, 5);
            set("savedProgress", old); call("continueGame");
            assertEquals(saved > 2, legacy.getBoolean(Settings.KEY_WOLVES_CHAPTER_TOLD, saved <= 2), "written on Continue, saved " + saved);
            assertEquals(saved > 3, legacy.getBoolean(Settings.KEY_OWLS_CHAPTER_TOLD, saved <= 3), "written on Continue, saved " + saved);
            int mask = (int) get("taleMask");
            assertEquals(saved > 2, (mask & TaleSpreads.bit(TaleSpreads.WOLVES_CHAPTER)) != 0, "saved " + saved);
            assertEquals(saved > 3, (mask & TaleSpreads.bit(TaleSpreads.OWLS_CHAPTER)) != 0, "saved " + saved);
            loadLevelAndPlay();
            if (saved == 4) continue; // forest-4 has no chapter
            ChapterSeam ahead = saved == 2 ? ChapterSeam.WOLVES : ChapterSeam.OWLS;
            walkToChapterRoom(chapterRoom(ahead));
            assertEquals("INTRO", state(), "the room still ahead tells its spread");
            assertTrue(old.chapterTold(ahead));
            finishStory();
        }
    }

    // ---- the map (D318) ----

    /** forest-1 just finished: the map is open and the level released. */
    private void openTheMapAfterForestOne() throws Exception {
        startNewGameOnForestOne();
        game.loadNextLevel();
        assertEquals("MAP", state()); assertNull(get("level")); assertFalse(game.isGameStarted());
    }

    /** The map's walk to its end, where it waits. */
    private void walkTheMap() throws Exception {
        for (int frame = 0; frame < 80; frame++) map(.05f);
        assertEquals("MAP", state());
    }

    /** One fresh Enter, and the frames in which the picture closes on the stop. */
    private void pressAndClose() throws Exception {
        held.clear(); map(.05f);
        held.add(Input.Keys.ENTER); map(.05f);
        for (int frame = 0; frame < 9 && "MAP".equals(state()); frame++) map(.05f);
    }

    @Test void theMapStaysUntilAPress() throws Exception {
        for (boolean instant : new boolean[]{false, true}) {
            set("instantText", instant);
            openTheMapAfterForestOne();
            for (int frame = 0; frame < 2400; frame++) map(.05f);
            assertEquals("MAP", state(), "two minutes and no press, instant text " + instant);
            pressAndClose();
            assertEquals("LOADING", state()); assertEquals(2, get("currentLevelIndex"));
            held.clear();
        }
    }

    @Test void aPressDuringTheWalkFinishesItAndTheNextOneLeaves() throws Exception {
        openTheMapAfterForestOne();
        for (int frame = 0; frame < 10; frame++) map(.05f);
        pressAndClose();
        assertEquals("MAP", state(), "that press only finished the walk");
        var walk = (com.jlogicsoftware.kimeria.ui.WorldMapWalk) get("mapWalk");
        assertTrue(walk.waiting()); assertEquals(1f, walk.walked());
        pressAndClose();
        assertEquals("LOADING", state());
    }

    @Test void aHeldButtonNeverLeavesTheMapAndAFreshPressDoes() throws Exception {
        startNewGameOnForestOne();
        held.add(Input.Keys.K);
        game.loadNextLevel();
        // The press lock alone would swallow a held key too, so the snapshot taken as the map opens is asked directly.
        assertFalse(((com.jlogicsoftware.kimeria.input.IntroInput) get("introInput")).skipPressed(Gdx.input), "the key held from the level is no press");
        walkTheMap();
        for (int frame = 0; frame < 200; frame++) map(.05f);
        assertEquals("MAP", state(), "held from the level");
        assertEquals(0f, ((com.jlogicsoftware.kimeria.ui.WorldMapWalk) get("mapWalk")).close(), "and it closes nothing");
        pressAndClose();
        assertEquals("LOADING", state(), "a fresh press leaves it");
    }

    @Test void aPressInTheFirstMomentIsIgnored() throws Exception {
        openTheMapAfterForestOne();
        held.add(Input.Keys.ENTER); map(.05f); held.clear(); map(.05f);
        assertEquals("MAP", state());
        assertFalse(((com.jlogicsoftware.kimeria.ui.WorldMapWalk) get("mapWalk")).waiting(), "the walk goes on");
    }

    @Test void theMapWaitsWhileThePlayerIsAwayAndThePressThatBringsThemBackDoesNothing() throws Exception {
        openTheMapAfterForestOne();
        walkTheMap(); // a press would leave it now
        game.pause();
        for (int frame = 0; frame < 200; frame++) map(.05f);
        assertEquals("MAP", state());
        game.resume();
        held.add(Input.Keys.ENTER); map(.05f);
        assertEquals("MAP", state());
        assertTrue(((com.jlogicsoftware.kimeria.ui.WorldMapWalk) get("mapWalk")).waiting(), "that press brought them back (D164)");
    }

    @Test void theLastMapGoesOnToTheEndingAndLeavesTheSaveAsTheEndingWould() throws Exception {
        progress.save(4); set("currentLevelIndex", 4);
        game.loadNextLevel();
        assertEquals("MAP", state()); assertTrue(progress.exists(), "the map touches no save");
        assertEquals(4, new SavedProgress(prefs, 5).nextLevelIndex());
        com.jlogicsoftware.kimeria.ui.WorldMapWalk walk = (com.jlogicsoftware.kimeria.ui.WorldMapWalk) get("mapWalk");
        assertEquals(4, walk.from()); assertEquals(com.jlogicsoftware.kimeria.ui.WorldMap.AFTER_FOREST, walk.to());
        game.loadNextLevel();
        assertEquals("MAP", state(), "a repeated exit callback changes nothing");
        leaveMap();
        assertEquals("ENDING", state()); assertTrue(progress.exists());
    }

    /** Whether the reader's map would leave the boss's figure out, opened from the pause menu in the level in play. */
    private boolean taleMapShowsTheBossFallen() throws Exception {
        Object before = get("uiState");
        call("openTale");
        Object map = field(get("tale"), "map");
        boolean fallen = (boolean) field(map, "bossFallen");
        set("uiState", before);
        return fallen;
    }

    private static Object field(Object owner, String name) throws Exception {
        var field = owner.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field.get(owner);
    }

    @Test void theTaleSoFarKnowsWhetherTheGuardianHasFallen() throws Exception {
        startNewGameOnForestOne();
        assertFalse(taleMapShowsTheBossFallen(), "no boss in this level");
        set("currentLevelIndex", 4);
        loadLevelAndPlay();
        assertEquals("forest-4", level().name);
        while (level().boss() == null) { // on to the guardian's room, hearing out the healer's short tales on the way
            call("enterNextRoom");
            if (!"HEALER".equals(state())) continue;
            if (healer().kind() != HealerDialogue.Kind.PRE_BOSS) { finishScripted(); continue; }
            var choose = KimeriaGame.class.getDeclaredMethod("chooseHealer", HealerDialogue.Choice.class);
            choose.setAccessible(true);
            choose.invoke(game, HealerDialogue.Choice.FIGHT);
        }
        assertFalse(taleMapShowsTheBossFallen(), "he stands");
        var energy = com.jlogicsoftware.kimeria.entity.enemy.Boss.class.getDeclaredField("energy");
        energy.setAccessible(true);
        energy.setInt(level().boss(), 0);
        assertTrue(taleMapShowsTheBossFallen(), "beaten, the exit still ahead");
    }

    @Test void neitherContinueNorRestartLevelNorADeathShowsTheMap() throws Exception {
        startNewGameOnForestOne();
        game.resetRoom(); assertEquals("PLAYING", state());
        call("restartLevel"); assertEquals("LOADING", state());
        loadLevelAndPlay();
        call("continueGame"); assertEquals("LOADING", state());
    }

    @Test void scriptedDialoguesAreSkippablePressByPressWithAtMostTwoPressesPerPage() throws Exception {
        for (HealerDialogue dialogue : List.of(HealerDialogue.taleFairy(false), HealerDialogue.taleWitch(false), HealerDialogue.taleFire(false), HealerDialogue.taleDen(false), HealerDialogue.taleTablet(false),
            HealerDialogue.firstDeath(), HealerDialogue.tutorialEnd(false))) {
            int presses = 0, pages = 1; HealerDialogue.Choice result = null;
            while (result == null && presses < 40) {
                Msg line = dialogue.currentLine(); int page = dialogue.page();
                result = dialogue.advance(Language.ENGLISH); presses++;
                if (line != dialogue.currentLine() || page != dialogue.page()) pages++;
            }
            assertEquals(HealerDialogue.Choice.CONTINUE, result);
            int lines = dialogue.kind() == HealerDialogue.Kind.TUTORIAL_END ? 4 : 1; // #773: a short piece is one line, the farewell four
            assertTrue(pages <= 2 * lines, "at most two pages to a line (D217): " + pages);
            assertTrue(presses <= 2 * pages, "skippable in at most two presses per page: " + presses);
        }
    }

    @Test void openingStartsTheFirstLevelAndEachCompletionSavesTheNextOne() throws Exception {
        // Order (D32, D243): forest-0 (tutorial) -> forest-1 -> forest-2 -> forest-3 -> forest-4 (the boss).
        assertEquals(List.of("forest-0", "forest-1", "forest-2", "forest-3", "forest-4"), get("LEVEL_NAMES"));
        call("newGame"); assertEquals("INTRO", state());
        finishStory();
        assertEquals("LOADING", state()); assertEquals(0, get("currentLevelIndex"));
        call("loadLevel"); // forest-0, the first level
        assertEquals("forest-0", ((Level) get("level")).name);
        game.loadNextLevel(); // D41: the tutorial's last room first opens the healer's farewell; the save is still the tutorial's room (D226)
        assertEquals("HEALER", state()); assertEquals(0, progress.nextLevelIndex());
        finishScripted(); // Checkpoint -> farewell -> forest-1
        leaveMap();
        assertEquals("LOADING", state()); assertEquals(1, get("currentLevelIndex"));
        assertEquals(1, new SavedProgress(prefs, 3).nextLevelIndex());
        call("loadLevel");
        assertEquals("forest-1", ((Level) get("level")).name);
        game.loadNextLevel(); // the map, saved already, then the next level
        assertEquals("MAP", state()); assertEquals(2, get("currentLevelIndex"));
        assertEquals(2, new SavedProgress(prefs, 5).nextLevelIndex());
        leaveMap();
        assertEquals("LOADING", state()); assertEquals(2, get("currentLevelIndex"));
        call("loadLevel");
        Level two = (Level) get("level");
        assertEquals("forest-2", two.name); assertFalse(two.hasBossEncounter()); assertTrue(two.hasNextRoom());
        call("beginLevelPlay");
        while (two.hasNextRoom()) { call("enterNextRoom"); if ("INTRO".equals(state())) finishStory(); } // to forest-verge, whose Checkpoint ends the level; forest-swing tells the wolves' chapter
        assertEquals("forest-verge", two.currentRoomName());
        game.loadNextLevel();
        leaveMap();
        assertEquals("LOADING", state()); assertEquals(3, get("currentLevelIndex"));
        assertEquals(3, new SavedProgress(prefs, 5).nextLevelIndex());
        call("loadLevel");
        Level three = (Level) get("level");
        assertEquals("forest-3", three.name); assertEquals("forest-nest", three.currentRoomName()); assertFalse(three.hasBossEncounter()); assertTrue(three.hasNextRoom());
        call("beginLevelPlay");
        while (three.hasNextRoom()) { call("enterNextRoom"); if ("HEALER".equals(state())) finishScripted(); if ("INTRO".equals(state())) finishStory(); } // to forest-brow, whose Checkpoint ends the level; forest-teeth opens the healer's word of the wolf dens (#995), heard out here
        game.loadNextLevel();
        leaveMap();
        assertEquals("LOADING", state()); assertEquals(4, get("currentLevelIndex"));
        assertEquals(4, new SavedProgress(prefs, 5).nextLevelIndex());
        call("loadLevel");
        Level boss = (Level) get("level");
        assertEquals("forest-4", boss.name); assertEquals("forest-hush", boss.currentRoomName()); assertTrue(boss.hasBossEncounter()); assertTrue(boss.hasNextRoom());
    }

    @Test void endingScrollUsesIntroMusicThenDeletesOnlyProgressAndOffersNewGame() throws Exception {
        for (Language language : Language.values()) {
            set("language", language); progress.save(4); set("currentLevelIndex", 4);
            held.add(Input.Keys.K); held.add(Input.Keys.D);
            game.loadNextLevel();
            leaveMap();
            IntroScreen ending = (IntroScreen) get("intro");
            assertEquals("ENDING", state()); assertEquals(Msg.ENDING_STORY.t(language), ending.text());
            assertNull(get("level")); assertNull(get("player")); assertFalse(game.isGameStarted());
            assertEquals(4, new SavedProgress(prefs, 5).nextLevelIndex());
            game.loadNextLevel(); assertSame(ending, get("intro"), "Duplicate callbacks cannot restart the ending");
            update(1); assertEquals(IntroScreen.State.FADE_IN, ending.state());
            assertEquals(.5f, musicVolume); assertTrue(musicStarts > 0);
            update(1); turnEveryPage();
            assertEquals(IntroScreen.State.FADE_OUT, ending.state());
            update(.5f); assertEquals(.5f, musicVolume);
            assertTrue(progress.exists(), "Save is cleared after the ending fades, not on entry");
            update(.5f);
            assertEquals("MAIN_MENU", state()); assertNull(get("intro")); assertEquals(0, musicVolume);
            assertTrue(musicStops > 0); assertFalse(new SavedProgress(prefs, 5).exists());
            assertEquals(Language.UKRAINIAN.name(), prefs.getString(Settings.KEY_LANGUAGE));
            assertTrue(prefs.getBoolean(Settings.KEY_LEFT_HANDED)); assertEquals(2, prefs.get().size());
            Menu menu = (Menu) get("mainMenu");
            assertFalse(menu.items.get(0).visible.getAsBoolean());
            assertEquals(Msg.NEW_GAME.t(language), menu.items.get(menu.selected).label.get());
            held.clear();
        }
    }

    @Test void anyFreshPressTurnsThePageButOnlyEscapeLeavesTheStory() throws Exception {
        call("newGame");
        IntroScreen story = (IntroScreen) get("intro");
        update(2); press(Input.Keys.K);
        assertEquals(IntroScreen.Phase.REVEAL, story.phase(), "the page was just shown: the lock swallows the press");
        update(IntroScreen.INPUT_LOCK_SECONDS + .01f); press(Input.Keys.K);
        assertEquals(IntroScreen.Phase.WAIT, story.phase(), "a press while the page appears shows it whole");
        press(Input.Keys.SPACE);
        assertEquals(IntroScreen.State.READING, story.state());
        assertEquals(IntroScreen.Phase.WAIT, story.phase(), "locked again after the page is whole");
        update(IntroScreen.INPUT_LOCK_SECONDS + .01f); press(Input.Keys.ESCAPE);
        assertEquals(IntroScreen.State.FADE_OUT, story.state(), "Escape leaves from any page, even on the first");
    }

    /** #1212: Left goes back a spread of the opening. */
    @Test void leftTurnsTheOpeningBackOneSpread() throws Exception {
        call("newGame");
        IntroScreen story = (IntroScreen) get("intro");
        update(2);
        for (int i = 0; i < 2; i++) { update(IntroScreen.INPUT_LOCK_SECONDS + .01f); press(Input.Keys.SPACE); update(20f); }
        assertEquals(3, story.pageIndex(), "the second spread");
        update(IntroScreen.INPUT_LOCK_SECONDS + .01f);
        press(Input.Keys.LEFT);
        assertEquals(1, story.pageIndex(), "the first spread, both leaves");
        assertEquals(IntroScreen.State.READING, story.state());
    }

    @Test void theSystemBackKeyLeavesTheStoryLikeEscapeInsteadOfTurningAPage() throws Exception {
        call("newGame");
        IntroScreen story = (IntroScreen) get("intro");
        update(2); update(IntroScreen.INPUT_LOCK_SECONDS + .01f); press(Input.Keys.BACK);
        assertEquals(IntroScreen.State.FADE_OUT, story.state());
    }

    @Test void aTapOnTheSkipButtonLeavesTheStoryAtOnceAndNeverAlsoTurnsAPage() throws Exception {
        call("newGame");
        IntroScreen story = (IntroScreen) get("intro");
        update(2); update(IntroScreen.INPUT_LOCK_SECONDS + .01f); // unlocked: a tap elsewhere would show the whole page
        tap(com.jlogicsoftware.kimeria.ui.TouchControls.SKIP_X, com.jlogicsoftware.kimeria.ui.TouchControls.SKIP_Y);
        assertEquals(IntroScreen.State.FADE_OUT, story.state());
        assertEquals(IntroScreen.Phase.REVEAL, story.phase(), "the tap on the button was not also a page turn");
        assertEquals(1, story.pageIndex(), "still the first spread");
    }

    @Test void touchShowsNoSkipHintText() throws Exception {
        call("newGame");
        update(2);
        assertEquals(IntroScreen.SkipHint.NONE, ((IntroScreen) get("intro")).skipHint(), "a touch device names no key (D118)");
    }

    @Test void aTapAwayFromTheSkipButtonStillTurnsThePage() throws Exception {
        call("newGame");
        IntroScreen story = (IntroScreen) get("intro");
        update(2); update(IntroScreen.INPUT_LOCK_SECONDS + .01f);
        tap(320, 200);
        assertEquals(IntroScreen.State.READING, story.state());
        assertEquals(IntroScreen.Phase.WAIT, story.phase());
    }

    @Test void theSkipButtonWorksWhileTheInputIsLockedAndOnTheEnding() throws Exception {
        call("newGame");
        IntroScreen opening = (IntroScreen) get("intro");
        update(2);
        assertTrue(opening.locked());
        tap(com.jlogicsoftware.kimeria.ui.TouchControls.SKIP_X, com.jlogicsoftware.kimeria.ui.TouchControls.SKIP_Y);
        assertEquals(IntroScreen.State.FADE_OUT, opening.state());
        update(2);
        progress.save(4); set("currentLevelIndex", 4);
        game.loadNextLevel(); leaveMap();
        IntroScreen ending = (IntroScreen) get("intro");
        assertEquals("ENDING", state());
        update(2);
        assertTrue(ending.locked());
        tap(com.jlogicsoftware.kimeria.ui.TouchControls.SKIP_X, com.jlogicsoftware.kimeria.ui.TouchControls.SKIP_Y);
        assertEquals(IntroScreen.State.FADE_OUT, ending.state());
    }

    @Test void freshEndingSkipReturnsToMenuInsteadOfStartingAnotherLevel() throws Exception {
        progress.save(4); set("currentLevelIndex", 4);
        game.loadNextLevel(); leaveMap(); update(2);
        held.add(Input.Keys.ESCAPE); update(.25f);
        assertEquals(IntroScreen.State.FADE_OUT, ((IntroScreen) get("intro")).state());
        update(1);
        assertEquals("MAIN_MENU", state()); assertEquals(-1f, get("levelLoadDelay"));
        assertFalse(progress.exists());
        held.clear();
        ((Menu) get("mainMenu")).confirmSelected();
        assertEquals("INTRO", state()); assertEquals(String.join("\n\n", Msg.INTRO_LEAF_1.t(Language.ENGLISH), Msg.INTRO_LEAF_2.t(Language.ENGLISH), Msg.INTRO_LEAF_3.t(Language.ENGLISH),
            Msg.INTRO_LEAF_4.t(Language.ENGLISH)), ((IntroScreen) get("intro")).text());
        finishStory();
        assertEquals("LOADING", state()); assertEquals(0, get("currentLevelIndex"));
        assertFalse(progress.exists());
    }

    /** #903: opening a page from another turns a leaf, none with Instant text; the page itself is already the new one. */
    @Test void openingASubPageTurnsALeafUnlessInstantTextIsOn() throws Exception {
        BookPage page = new BookPage(new Assets() {
            @Override public TextureRegion region(String path, float x, float y, float w, float h) { return new TextureRegion(); }
        });
        set("bookPage", page);
        set("settings", new Settings(prefs)); // opening Video reads the saved modes
        for (boolean instant : new boolean[]{false, true}) {
            set("instantText", instant);
            String[][] opens = {{"mainMenu", "ABOUT", "ABOUT"}, {"mainMenu", "OPTIONS", "OPTIONS"},
                {"optionsMenu", "CONTROLS", "CONTROLS"}, {"optionsMenu", "ASSIST", "ASSIST"},
                {"optionsMenu", "VIDEO", "VIDEO"}, {"optionsMenu", "AUDIO", "AUDIO"}};
            for (String[] open : opens) {
                page.stopTurn();
                Menu menu = (Menu) get(open[0]);
                String label = Msg.valueOf(open[1]).t((Language) get("language"));
                menu.items.stream().filter(item -> item.label.get().equals(label)).findFirst().orElseThrow().action.run();
                assertEquals(open[2], state());
                assertEquals(!instant, page.turning(), open[2] + " instant=" + instant);
                assertFalse(page.turningBack(), open[2] + ": forward");
            }
        }
    }

    /** The author, 2026-12-10: Back turns a page backward. The Back row, Cancel and Esc / pad B (the menu's back action) alike. */
    @Test void returningFromAPageTurnsALeafBackUnlessInstantTextIsOn() throws Exception {
        BookPage page = new BookPage(new Assets() {
            @Override public TextureRegion region(String path, float x, float y, float w, float h) { return new TextureRegion(); }
        });
        set("bookPage", page);
        Language language = (Language) get("language");
        for (boolean instant : new boolean[]{false, true}) {
            set("instantText", instant);
            String[][] returns = {{"confirmNewGameMenu", "CANCEL", "MAIN_MENU"}, {"aboutMenu", "BACK", "MAIN_MENU"},
                {"optionsMenu", "BACK", "MAIN_MENU"}, {"videoMenu", "BACK", "OPTIONS"}, {"audioMenu", "BACK", "OPTIONS"},
                {"controlsMenu", "BACK", "OPTIONS"}, {"assistMenu", "BACK", "OPTIONS"}};
            for (String[] way : returns) {
                Menu menu = (Menu) get(way[0]);
                String label = Msg.valueOf(way[1]).t(language);
                Runnable row = menu.items.stream().filter(item -> item.label.get().equals(label)).findFirst().orElseThrow().action;
                for (Runnable back : new Runnable[]{row, menu::back}) {
                    page.stopTurn();
                    back.run();
                    assertEquals(way[2], state(), way[0]);
                    assertEquals(!instant, page.turningBack(), way[0] + " instant=" + instant);
                }
            }
        }
        // Play on the web start screen reaches the main menu too, but no page is turned back there.
        page.stopTurn();
        set("instantText", false);
        ((Menu) get("webStartMenu")).confirmSelected();
        assertEquals("MAIN_MENU", state());
        assertFalse(page.turning());
    }

    /**
     * #415: the arms that mark the selected button sit outside it, inside the 640x360 screen and inside the button's own row,
     * for the pause menu, the one menu {@code Overlay.buttons} still draws (the others are rows of the book, #903), in every
     * language, measured with the shipped fonts.
     */
    @Test void selectionArmsStayOnScreenBesideEveryButtonOfEveryMenu() throws Exception {
        BitmapFont button = new MetricsFont(com.jlogicsoftware.kimeria.ui.FontSizes.BUTTON);
        Overlay overlay = new Overlay(new Assets() {
            @Override public BitmapFont font(int size) { return new MetricsFont(size); }
        }, 640, 360, null);
        int menus = 0;
        for (Language language : Language.values()) {
            set("language", language);
            Menu menu = (Menu) get("pauseMenu");
            String where = language.code();
            float width = overlay.buttonsWidth(menu), x = 320f - width / 2f;
            assertTrue(width <= Overlay.MAX_BUTTONS_W, where);
            assertEquals(Overlay.BUTTON_W, menu.buttonWidth, where);
            for (int i = 0; i < menu.items.size(); i++) {
                String label = menu.items.get(i).label.get();
                assertTrue(new com.badlogic.gdx.graphics.g2d.GlyphLayout(button, label).width <= width - 48, where + " " + label);
            }
            float left = Overlay.selectionArmsLeftX(x), right = Overlay.selectionArmsRightX(x, width);
            assertTrue(left >= Overlay.SCREEN_MARGIN, where + " left arms at " + left);
            assertTrue(right + Overlay.SELECTION_ARMS_W <= 640 - Overlay.SCREEN_MARGIN, where + " right arms end " + right);
            // Outside the gold frame by the gap: they can never cover a label.
            assertEquals(x - Overlay.SELECTED_FRAME - Overlay.SELECTION_ARMS_GAP, left + Overlay.SELECTION_ARMS_W, 1e-3f, where);
            assertEquals(x + width + Overlay.SELECTED_FRAME + Overlay.SELECTION_ARMS_GAP, right, 1e-3f, where);
            menus++;
        }
        assertEquals(Language.values().length, menus);
        // Within the selected row: never into the 8 px gap or the next button, whichever row is selected.
        float top = Overlay.selectionArmsTop(100f);
        assertTrue(top >= 100f && top + Overlay.SELECTION_ARMS_H <= 100f + Overlay.BUTTON_H, "arms rows " + top);
        // Even a label wider than the screen keeps the arms on screen (the cap, not the text, bounds the width).
        Menu wide = new Menu(null, null, List.of(new com.jlogicsoftware.kimeria.ui.MenuItem("W".repeat(200), () -> {})), null);
        assertEquals(Overlay.MAX_BUTTONS_W, overlay.buttonsWidth(wide));
        assertEquals(Overlay.SCREEN_MARGIN, Overlay.selectionArmsLeftX(320f - Overlay.MAX_BUTTONS_W / 2f), 1e-3f);
    }
}
