package com.jlogicsoftware.kimeria;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.backends.headless.HeadlessPreferences;
import com.badlogic.gdx.files.FileHandle;
import com.jlogicsoftware.kimeria.effects.RoomRippleFx;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.localization.Language;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.ui.TaleSpreads;
import com.jlogicsoftware.kimeria.ui.FairyGuide;
import com.jlogicsoftware.kimeria.ui.FifthDeathPage;
import com.jlogicsoftware.kimeria.localization.Msg;
import com.jlogicsoftware.kimeria.ui.HealerDialogue;
import com.jlogicsoftware.kimeria.ui.Overlay;
import com.jlogicsoftware.kimeria.ui.PauseBook;
import com.jlogicsoftware.kimeria.ui.TouchControls;
import com.jlogicsoftware.kimeria.world.Level;
import com.jlogicsoftware.kimeria.world.RoomFade;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import com.jlogicsoftware.kimeria.testsupport.RoomEdge;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Death-to-control time and the first-death line (#341, D81), on the real game: a real KimeriaGame, Level and Player,
 * stepped through {@code KimeriaGame.updatePlay}, the gameplay half of every rendered frame. The hero is killed on frame
 * 0 while Right is held; control is the first frame his X moves again.
 *
 * It also pins the control timing of a forward room change (#606).
 *
 * Before #341 (measured the same way, 2026-11-16, origin/main ba1410b): a hit took 67 frames at 60 Hz (1.117 s: 0.70 s
 * slow motion, then the 0.40 s appear clip under a 0.35 s camera pan), a pit 25 frames (0.417 s). D81 pins the hit at
 * 58 frames (0.967 s) and keeps the pit at 25; neither may grow without a new decision.
 */
class KimeriaGameDeathTimingTest {
    private static final float HUSH_X = RoomEdge.x("forest-4", "forest-hush");
    private static final int HZ = 60, FAST_HZ = 144;
    private static final int HIT_CONTROL_FRAMES = 58, PIT_CONTROL_FRAMES = 25, BEFORE_HIT_CONTROL_FRAMES = 67;
    /** The fifth death of a run alone: 0.9 s longer than a blow, for the child's words to be read (D217, the author 2026-12-10). */
    private static final int BOOK_CONTROL_FRAMES = 113; // measured: one frame of float accumulation over 58 + 54
    /** forest-1: no piece opens in its first rooms (the witch and the fire open on entering rooms 4 and 9, #773), so the first death is the first dialogue. */
    private static final int LEVEL = 1;
    /** forest-4: its pre-boss healer offers the collection return. */
    private static final int BOSS_LEVEL = KimeriaGame.levelNames().indexOf("forest-4");
    private static final int MAX_ROOMS = 20;
    private static final int SETTLE_SECONDS = 1, MAX_SECONDS = 4;

    @TempDir Path directory;
    private final HeadlessLevelHarness harness = new HeadlessLevelHarness();
    private KimeriaGame game;
    private SavedProgress progress;
    private float step;

    private Object get(String name) throws Exception { Field f = KimeriaGame.class.getDeclaredField(name); f.setAccessible(true); return f.get(game); }
    private void set(String name, Object value) throws Exception { Field f = KimeriaGame.class.getDeclaredField(name); f.setAccessible(true); f.set(game, value); }
    private void call(String name) throws Exception { Method m = KimeriaGame.class.getDeclaredMethod(name); m.setAccessible(true); m.invoke(game); }
    private Player player() throws Exception { return (Player) get("player"); }
    private String state() throws Exception { return get("uiState").toString(); }

    @BeforeEach void setUp() { harness.setUp(); }
    @AfterEach void restore() { harness.restoreGlobals(); }

    /** A game at {@code hz} with a real save backend, before any run. */
    private void build(int hz) throws Exception {
        step = 1f / hz;
        final float frame = step;
        Gdx.graphics = (Graphics) Proxy.newProxyInstance(Graphics.class.getClassLoader(), new Class<?>[]{Graphics.class},
            (p, m, args) -> m.getName().equals("getDeltaTime") ? frame : m.getReturnType() == boolean.class ? false
                : m.getReturnType() == int.class ? 0 : m.getReturnType() == float.class ? 0f : m.getReturnType() == long.class ? 0L : null);
        game = new KimeriaGame();
        Assets assets = harness.assets();
        set("assets", assets);
        set("touchControls", new TouchControls(assets, game,
            new com.badlogic.gdx.utils.viewport.Viewport() { @Override public com.badlogic.gdx.math.Vector2 unproject(com.badlogic.gdx.math.Vector2 v) { return v; } },
            640, 360, true));
        set("overlay", new Overlay(assets, 640, 360, null));
        set("playSounds", false);
        HeadlessPreferences prefs = new HeadlessPreferences(new FileHandle(directory.resolve("settings-" + hz + ".xml").toFile()));
        progress = new SavedProgress(prefs, KimeriaGame.levelNames().size());
        set("savedProgress", progress);
        call("buildMenus"); // Restart Level resets the pause menu's selection
    }

    /** Starts a run on forest-1 ({@code newRun}: a New Game; otherwise Continue) and lets the hero settle on the floor. */
    private void start(boolean newRun) throws Exception { start(LEVEL, newRun); }

    private void start(int levelIndex, boolean newRun) throws Exception {
        Class<?> data = Class.forName(KimeriaGame.class.getName() + "$StartData");
        Constructor<?> make = data.getDeclaredConstructor(int.class, int.class, boolean.class); make.setAccessible(true);
        Method startGame = KimeriaGame.class.getDeclaredMethod("startGame", data); startGame.setAccessible(true);
        startGame.invoke(game, make.newInstance(levelIndex, 0, newRun));
        call("loadLevel"); call("beginLevelPlay");
        assertEquals("PLAYING", state());
        frames(Math.round(SETTLE_SECONDS / step));
    }

    private void frame() throws Exception {
        Method update = KimeriaGame.class.getDeclaredMethod("updatePlay", float.class, get("uiState").getClass(), boolean.class);
        update.setAccessible(true);
        Object atStart = get("uiState");
        update.invoke(game, step, atStart, "PLAYING".equals(atStart.toString()));
    }

    private void frames(int count) throws Exception { for (int i = 0; i < count; i++) frame(); }

    private void die(boolean hit) throws Exception {
        Player hero = player();
        if (hit) hero.collidedWithActor(true);
        else { Method die = Player.class.getDeclaredMethod("die", boolean.class); die.setAccessible(true); die.invoke(hero, false); }
    }

    /** Frames from the killing frame (0) until the hero, Right held, moves again; dialogue is answered as it opens. */
    private int controlFrames(boolean hit) throws Exception {
        harness.held.add(Input.Keys.RIGHT); harness.held.add(Input.Keys.D);
        Player dying = player();
        die(hit);
        float startX = Float.NaN;
        for (int f = 1; f <= MAX_SECONDS / step; f++) {
            frame();
            Player now = player();
            if (now != dying && Float.isNaN(startX)) startX = now.position.x;
            if (!Float.isNaN(startX) && now.position.x > startX) {
                harness.held.clear();
                return f;
            }
        }
        harness.held.clear();
        return fail("control never returned");
    }

    private HealerDialogue healer() throws Exception { return (HealerDialogue) get("healer"); }

    private void answerHealer() throws Exception {
        Method choose = KimeriaGame.class.getDeclaredMethod("chooseHealer", HealerDialogue.Choice.class); choose.setAccessible(true);
        choose.invoke(game, HealerDialogue.Choice.CONTINUE);
        assertEquals("PLAYING", state());
    }

    /** Kills the hero and runs to the room rebuild; returns the dialogue that opened, or null. */
    private HealerDialogue dieAndRebuild(boolean hit) throws Exception {
        Player dying = player();
        die(hit);
        for (int f = 0; f < MAX_SECONDS / step && player() == dying; f++) frame();
        assertNotSame(dying, player(), "the room was rebuilt");
        HealerDialogue opened = healer();
        if (opened != null) answerHealer();
        frames(Math.round(SETTLE_SECONDS / step));
        return opened;
    }

    @Test void aHitGivesControlBackAt58FramesAt60HzNineFewerThanBefore() throws Exception {
        build(HZ); start(false); // told already (a Continue with no key): no dialogue in the way
        int frames = controlFrames(true);
        assertEquals(HIT_CONTROL_FRAMES, frames, "0.967 s at 60 Hz (D81)");
        assertTrue(frames < BEFORE_HIT_CONTROL_FRAMES);
    }

    @Test void aHitTakesTheSameRealTimeAt144Hz() throws Exception {
        build(FAST_HZ); start(false);
        float seconds = controlFrames(true) * step;
        assertEquals(HIT_CONTROL_FRAMES / (float) HZ, seconds, 2f / HZ, "0.967 s at any frame rate, within a 60 Hz frame or two");
    }

    @Test void aPitStaysAt25Frames() throws Exception {
        build(HZ); start(false);
        assertEquals(PIT_CONTROL_FRAMES, controlFrames(false), "0.417 s, unchanged by #341");
    }

    /** The Swamp's hummocks: open black water 32 px wide and more between them. */
    private static final int POSTS = 2;
    /** How far over the water his feet start, px: off a hummock that has gone under, off a bank or a broken crust, from a jump. */
    private static final float[] WATER_DROPS = {1, 16, 90};

    /** Frames from the one in which his feet pass the black water's surface to the room's rebuild and to control, Right held. */
    private int[] waterFrames(float drop) throws Exception {
        start(false);
        intoTheSwamp();
        return fallIn(drop);
    }

    private void intoTheSwamp() throws Exception {
        set("level", new Level(harness.assets(), game, player(), "swamp-1", com.badlogic.gdx.math.Rectangle::new)); // no campaign reaches the Swamp yet (#126)
        for (int room = 0; room < POSTS; room++) enterNextRoom();
        frames(SETTLE_SECONDS * HZ);
    }

    private int[] fallIn(float drop) throws Exception {
        Level level = (Level) get("level");
        Player hero = player();
        float surface = ((com.jlogicsoftware.kimeria.entity.objects.Hummock) level.ground.fallingPlatforms.get(0)).waterLine();
        com.badlogic.gdx.math.Rectangle body = hero.hitboxBounds();
        float open = level.ground.fallingPlatforms.get(0).getX() - 24;
        hero.position.add(open - body.x - body.width / 2, surface - drop - body.y - body.height);
        hero.velocity.setZero();
        int touched = -1, rebuilt = -1;
        float startX = Float.NaN;
        for (int f = 0; f < MAX_SECONDS * HZ; f++) {
            frame();
            Player now = player();
            body = now.hitboxBounds();
            if (touched < 0 && body.y + body.height >= surface) { touched = f; harness.held.add(Input.Keys.RIGHT); harness.held.add(Input.Keys.D); }
            if (now != hero && rebuilt < 0) { rebuilt = f; startX = now.position.x; }
            if (rebuilt >= 0 && now.position.x > startX) { harness.held.clear(); return new int[]{rebuilt - touched, f - touched}; }
        }
        return fail("control never returned");
    }

    /**
     * The Swamp's black water (D359). Measured the same way before it (the deadline under the picture, origin/main 18cc7e1a), from the surface: the room was rebuilt after
     * 23, 17 and 11 frames and control came after 47, 41 and 35.
     */
    @Test void blackWaterGivesControlBackAsSoonAsABlowDoes() throws Exception {
        build(HZ);
        int[][] pinned = {{46, 62}, {44, 60}, {43, 59}};
        for (int i = 0; i < WATER_DROPS.length; i++) {
            int[] frames = waterFrames(WATER_DROPS[i]);
            assertArrayEquals(pinned[i], frames, "from " + WATER_DROPS[i] + " px over it");
            assertTrue(frames[1] <= HIT_CONTROL_FRAMES + 4, "a blow's 58 and the way to 4 px under the surface");
        }
    }

    @Test void aFifthDeathInBlackWaterWaitsForTheReading() throws Exception {
        build(HZ); start(true);
        dieUpToTheFourth();
        intoTheSwamp();
        ((int[]) get("roomDeaths"))[((Level) get("level")).currentRoomIndex()] = FifthDeathPage.DEATH - 1;
        int[] frames = fallIn(16);
        assertArrayEquals(new int[]{125, 141}, frames, "the page opens 0.45 s later than after a blow, as he goes under");
        assertFalse(page().active());
    }

    @Test void theRoomIsRebuiltAtTheBlackOfTheDeathFadeAndTheCameraSnaps() throws Exception {
        build(HZ); start(false);
        Player dying = player();
        die(true);
        RoomFade fade = (RoomFade) get("deathFade");
        int fadeStart = -1, rebuilt = -1;
        for (int f = 1; f <= MAX_SECONDS * HZ && rebuilt < 0; f++) {
            frame();
            if (fadeStart < 0 && fade.active()) fadeStart = f;
            if (player() != dying) {
                rebuilt = f;
                assertTrue(fade.dark(), "rebuilt under black");
                assertEquals(1f, fade.alpha());
            }
        }
        assertEquals(Math.round(Player.THREAD_TAUT * HZ), fadeStart, 1, "the fade starts as the thread goes taut (0.45 s)");
        assertEquals(Math.round((Player.THREAD_TAUT + RoomFade.HALF_SECONDS) * HZ), rebuilt, 1, "black at 0.70 s, where the slow motion ended");
        assertFalse((boolean) get("cameraPanning"), "the jump is hidden by the fade, not shown as a pan");
        assertFalse((boolean) get("roomResetPending"));
    }

    @Test void theFirstDeathOfANewRunOpensTheLineOnceAndItIsSavedAtOnce() throws Exception {
        build(HZ); start(true);
        assertFalse(progress.firstDeathTold(), "New Game clears it");
        HealerDialogue first = dieAndRebuild(true);
        assertNotNull(first, "the first death opens the line");
        assertEquals(HealerDialogue.Kind.FIRST_DEATH, first.kind());
        assertTrue(progress.firstDeathTold(), "written when it opens, not at level completion");
        assertNull(dieAndRebuild(true), "never on a later death");
        assertNull(dieAndRebuild(false), "nor on a later pit");
    }

    @Test void aPitCanBeTheFirstDeath() throws Exception {
        build(HZ); start(true);
        HealerDialogue first = dieAndRebuild(false);
        assertNotNull(first);
        assertEquals(HealerDialogue.Kind.FIRST_DEATH, first.kind());
    }

    @Test void restartLevelIsNotADeath() throws Exception {
        build(HZ); start(true);
        call("restartLevel"); call("loadLevel"); call("beginLevelPlay");
        assertNull(healer());
        assertFalse(progress.firstDeathTold(), "still untold after Restart Level");
        assertNotNull(dieAndRebuild(true), "the first real death still opens it");
    }

    /**
     * #773, D188: a player who has not died is told about the thread in the first pre-boss meeting, on the extra line after Edgard's
     * reply; opening the meeting marks the first death as told and saves it at once. A collection return is not a death and has no
     * such line; a later death, in the boss fight or anywhere, opens no first-death line, as the thread is already tied.
     */
    @Test void theFirstBossMeetingTiesTheThreadSoNoFirstDeathLineFollowsAReturnOrADeath() throws Exception {
        build(HZ); start(BOSS_LEVEL, true);
        assertFalse(progress.firstDeathTold(), "New Game clears it");
        Method enter = KimeriaGame.class.getDeclaredMethod("enterNextRoom"); enter.setAccessible(true);
        enterUntilHealer(enter);
        assertNotNull(healer(), "the pre-boss healer meeting opened");
        assertEquals(HealerDialogue.Kind.PRE_BOSS, healer().kind());
        assertTrue(healer().tiesThread(), "a player who has not died hears the thread line in the first meeting");
        assertTrue(progress.firstDeathTold(), "written when the meeting opens");
        assertTrue((boolean) get("firstDeathTold"));
        for (int told : new int[]{(int) get("taleMask"), progress.taleMask()}) { // #1227: the book holds the words heard here, and the save knows which
            assertTrue(TaleSpreads.told(told, TaleSpreads.THREAD_BOSS));
            assertFalse(TaleSpreads.told(told, TaleSpreads.THREAD), "not the first death's");
        }
        Method choose = KimeriaGame.class.getDeclaredMethod("chooseHealer", HealerDialogue.Choice.class); choose.setAccessible(true);
        Player before = player();
        choose.invoke(game, HealerDialogue.Choice.RETURN);
        assertNotSame(before, player(), "returned to the first entrance with a fresh hero");
        assertEquals("PLAYING", state());
        frames(Math.round(SETTLE_SECONDS / step));
        assertNull(healer(), "a collection return opens no first-death line");
        assertNull(dieAndRebuild(true), "nor does a later death: the thread is already tied");
        enterUntilHealer(enter);
        assertNotNull(healer(), "the return meeting");
        assertFalse(healer().tiesThread(), "a return meeting has no thread line");
    }

    @Test void aPlayerWhoDiedEarlierHearsNoThreadLineInTheFirstBossMeeting() throws Exception {
        build(HZ); start(BOSS_LEVEL, false); // told already
        Method enter = KimeriaGame.class.getDeclaredMethod("enterNextRoom"); enter.setAccessible(true);
        enterUntilHealer(enter);
        assertNotNull(healer());
        assertFalse(healer().tiesThread());
        assertNotEquals(Msg.HEALER_TALE_THREAD_BOSS, healer().currentLine());
    }

    @Test void continueNeverRepeatsItAndADeathlessSaveStillHearsItOnce() throws Exception {
        build(HZ); start(true);
        progress.save(LEVEL); // a level was completed without a death
        build(HZ); start(false); // the app was closed, then Continue
        assertNotNull(dieAndRebuild(true), "not told yet in this run");
        build(HZ); start(false); // closed again before the next save, then Continue
        assertNull(dieAndRebuild(true), "Continue never repeats it");
        build(HZ); start(true); // a New Game is a new run
        assertNotNull(dieAndRebuild(true));
    }

    @Test void aSaveWithoutTheKeyCountsAsTold() throws Exception {
        build(HZ);
        progress.save(LEVEL); // written before the line existed: no first-death key
        assertTrue(progress.firstDeathTold());
        start(false);
        assertNull(dieAndRebuild(true));
    }

    private FifthDeathPage page() throws Exception { return (FifthDeathPage) get("deathPage"); }

    /** The deaths before the one that opens the child's page. */
    private void dieUpToTheFourth() throws Exception {
        for (int death = 1; death < FifthDeathPage.DEATH; death++) {
            dieAndRebuild(true);
            assertFalse(page().active(), "no page at death " + death);
        }
    }

    /** #904, D217: the fifth death of a New Game run opens the child's page; its words stand 1.5 s and control waits for them. */
    @Test void theFifthDeathShowsTheChildsPageAndHoldsControlWhileItsWordsAreRead() throws Exception {
        build(HZ); start(true);
        dieUpToTheFourth();
        harness.held.add(Input.Keys.RIGHT); harness.held.add(Input.Keys.D);
        Player dying = player();
        die(true);
        assertTrue(page().active());
        assertTrue(dying.diedUnderBook());
        float startX = Float.NaN;
        int shownFrom = -1, shownTo = -1, control = -1, words = 0;
        for (int f = 1; f <= MAX_SECONDS * HZ && control < 0; f++) {
            frame();
            Player now = player();
            assertEquals(Player.NO_PULL, now.pullFrame(), "no silver thread and no pull pose, frame " + f);
            if (page().showing()) { if (shownFrom < 0) shownFrom = f; shownTo = f; }
            if (page().wordsShown()) words++;
            if (now != dying && Float.isNaN(startX)) startX = now.position.x;
            if (!Float.isNaN(startX) && now.position.x > startX) control = f;
        }
        harness.held.clear();
        assertEquals(BOOK_CONTROL_FRAMES, control, "1.883 s: a blow's 0.967 s and the reading");
        assertEquals(1.5f * HZ, words, 1.5f, "the words stand for 1.5 s");
        assertEquals(Math.round(FifthDeathPage.SHOW_AT * HZ), shownFrom, 1, "the book is there almost at once");
        assertEquals(Math.round(FifthDeathPage.GONE_AT * HZ), shownTo, 2);
        assertTrue(shownTo < control, "no book on the screen once the hero is the player's: " + shownTo + " against " + control);
        assertFalse(page().active());
    }

    @Test void aFifthDeathInAPitWaitsForTheReadingTooAndTheNextPitIsAsUsual() throws Exception {
        build(HZ); start(true);
        dieUpToTheFourth();
        assertEquals(BOOK_CONTROL_FRAMES, controlFrames(false), "this once the pit waits for the page");
        frames(SETTLE_SECONDS * HZ);
        assertEquals(PIT_CONTROL_FRAMES, controlFrames(false), "the sixth death is as it always was");
        assertFalse(page().active());
    }

    @Test void theSixthDeathPullsTheThreadAgain() throws Exception {
        build(HZ); start(true);
        dieUpToTheFourth();
        dieAndRebuild(true);
        Player dying = player();
        die(true);
        frames(Math.round(Player.THREAD_DRAW_END * HZ));
        assertFalse(dying.diedUnderBook());
        assertEquals(Player.PULL_TUG, dying.pullFrame());
        assertFalse(page().active());
    }

    private void enterNextRoom() throws Exception { call("enterNextRoom"); }

    /** D276: every location counts its own deaths; the fifth in one opens the page there, once, and the next room starts from zero. */
    @Test void thePageComesOncePerRoomAndEveryRoomCountsItsOwn() throws Exception {
        build(HZ); start(true);
        dieUpToTheFourth();
        enterNextRoom();
        dieUpToTheFourth(); // four in the next room: its own count, not the run's
        Player dying = player();
        die(true);
        assertTrue(page().active(), "the fifth death in this room");
        for (int f = 0; f < MAX_SECONDS / step && player() == dying; f++) frame();
        frames(Math.round(FifthDeathPage.GONE_AT * HZ) + Math.round(SETTLE_SECONDS / step));
        assertFalse(page().active());
        die(true);
        assertFalse(page().active(), "once for this room");
        enterNextRoom();
        dieUpToTheFourth();
        die(true);
        assertTrue(page().active(), "the room after it counts again");
    }

    /** D276: deaths spread over rooms never add up; Restart Level and Continue count a room from zero. */
    @Test void deathsInDifferentRoomsDoNotAddUpAndARestartOrContinueStartsTheCountAgain() throws Exception {
        build(HZ); start(true);
        for (int room = 0; room < 3; room++) { // six deaths in all, never five in one room
            dieAndRebuild(true);
            dieAndRebuild(true);
            assertFalse(page().active(), "two deaths in room " + room);
            enterNextRoom();
        }
        build(HZ); start(true);
        dieUpToTheFourth();
        call("restartLevel"); call("loadLevel"); call("beginLevelPlay");
        dieUpToTheFourth(); // Restart Level counts the room again
        build(HZ); start(false); // the app was closed, then Continue
        dieUpToTheFourth();
        die(true);
        assertTrue(page().active(), "a Continue counts the room again from zero");
    }

    @Test void aPauseHoldsThePage() throws Exception {
        build(HZ); start(true);
        dieUpToTheFourth();
        die(true);
        frames(Math.round(FifthDeathPage.SHOW_AT * HZ) + 2);
        assertTrue(page().wordsShown());
        game.togglePause();
        frames(2 * HZ);
        assertTrue(page().wordsShown(), "the page waits with the death it covers");
        game.togglePause();
        frames(Math.round(FifthDeathPage.GONE_AT * HZ));
        assertFalse(page().active());
    }

    @Test void leavingTheLevelTakesThePageWithIt() throws Exception {
        build(HZ); start(true);
        dieUpToTheFourth();
        die(true);
        call("restartLevel");
        assertFalse(page().active());
    }

    /**
     * #606: a forward room change on the real game loop. The entering ripple starts on a clear screen, the hero is drawn out of it, and
     * the world (and so control) waits for the hold after the fade-in.
     */
    @Test void aRoomChangeShowsTheEnteringRippleOnAClearScreenBeforeControl() throws Exception {
        build(HZ); start(false);
        Level level = (Level) get("level");
        RoomFade fade = (RoomFade) get("roomFade");
        Player leaver = player();
        leaver.position.set(level.portal().centreX() - leaver.size.x / 2, level.portal().centreY() - leaver.size.y / 2);
        harness.held.add(Input.Keys.RIGHT); harness.held.add(Input.Keys.D);
        for (int f = 0; f < MAX_SECONDS * HZ && player() == leaver; f++) frame();
        assertNotSame(leaver, player(), "the room changed");
        Player hero = player();
        float startX = hero.position.x;
        int started = -1, seen = -1, control = -1;
        for (int f = 1; f <= MAX_SECONDS * HZ && control < 0; f++) {
            frame();
            if (started < 0 && level.roomRipple().motes().count() > 0) {
                started = f;
                assertTrue(fade.alpha() <= .001f, "clear screen, alpha " + fade.alpha());
                assertTrue(level.roomRipple().heroUnseen(), "the ripple starts before the hero is drawn");
            }
            if (seen < 0 && !level.roomRipple().heroUnseen()) seen = f;
            if (hero.position.x != startX) control = f;
        }
        harness.held.clear();
        assertEquals(RoomRippleFx.ENTER_DELAY_SECONDS * HZ, started, 1, "the ripple starts as the fade-in ends");
        assertEquals((RoomRippleFx.ENTER_DELAY_SECONDS + RoomRippleFx.REVEAL_SECONDS) * HZ, seen, 1, "the hero appears out of it");
        assertEquals((RoomFade.HALF_SECONDS + RoomRippleFx.ARRIVE_HOLD_SECONDS) * HZ + 1, control, 1, "control returns after the hold");
        assertFalse(fade.active());
    }

    /** The fairy's modes over {@code seconds} of play: whether she played her arrival twinkle, and the last mode. */
    private boolean fairyTwinkles(float seconds) throws Exception {
        FairyGuide fairy = ((Level) get("level")).fairy();
        boolean twinkled = false;
        for (int f = 0; f < Math.round(seconds / step); f++) { frame(); twinkled |= fairy.mode() == FairyGuide.Mode.APPEAR; }
        assertEquals(FairyGuide.Mode.IDLE, fairy.mode(), "she is back at his shoulder, so the check saw her present");
        return twinkled;
    }

    /** D82: the fairy arrives once, with the fairy piece (#773). A New Game on forest-0 opens it; closing it starts her twinkle. */
    @Test void closingTheFairyPieceStartsTheFairysArrival() throws Exception {
        build(HZ);
        Class<?> data = Class.forName(KimeriaGame.class.getName() + "$StartData");
        Constructor<?> make = data.getDeclaredConstructor(int.class, int.class, boolean.class); make.setAccessible(true);
        Method startGame = KimeriaGame.class.getDeclaredMethod("startGame", data); startGame.setAccessible(true);
        startGame.invoke(game, make.newInstance(KimeriaGame.levelNames().indexOf("forest-0"), 0, true));
        call("loadLevel"); call("beginLevelPlay");
        assertEquals(HealerDialogue.Kind.TALE_FAIRY, healer().kind());
        answerHealer();
        assertTrue(fairyTwinkles(SETTLE_SECONDS), "closing the fairy piece plays her arrival twinkle");
    }

    /** D82 with D81: the first-death line shares the fairy piece's CONTINUE path, but closing it does not replay her arrival. */
    @Test void closingTheFirstDeathLineDoesNotReplayTheFairysArrival() throws Exception {
        build(HZ); start(true);
        Player dying = player();
        die(true);
        for (int f = 0; f < MAX_SECONDS / step && healer() == null; f++) frame();
        assertNotSame(dying, player(), "the room was rebuilt");
        assertEquals(HealerDialogue.Kind.FIRST_DEATH, healer().kind());
        answerHealer();
        assertFalse(fairyTwinkles(SETTLE_SECONDS), "no twinkle after the first-death line, through the landing and after");
    }

    // ---- #773: the short tales ----

    private static final String TRAPS = "forest-1-traps", ROUTE = "forest-1-route", ESCALATORS = "forest-1-escalators";

    /** Enters rooms until a healer scene is open; the tablet's piece of the room before the guardian (#994) is closed and the walk goes on to the meeting. */
    private void enterUntilHealer(Method enter) throws Exception {
        for (int room = 0; room < MAX_ROOMS && healer() == null; room++) {
            enter.invoke(game);
            if (healer() != null && healer().kind() == HealerDialogue.Kind.TALE_TABLET) answerHealer();
        }
    }

    private void enterRoom() throws Exception {
        Method enter = KimeriaGame.class.getDeclaredMethod("enterNextRoom"); enter.setAccessible(true);
        enter.invoke(game);
    }

    /**
     * Enters rooms one at a time (as the room fade does at its black) until {@code room} is entered; returns the pieces that opened on
     * the way as {@code kind@room}, each closed at once. A piece that opens must find the game paused and the room just built.
     */
    private java.util.List<String> walkTo(String room) throws Exception {
        java.util.List<String> opened = new java.util.ArrayList<>();
        for (int guard = 0; guard < 20 && !level().currentRoomName().equals(room); guard++) {
            enterRoom();
            if (healer() != null) {
                opened.add(healer().kind() + "@" + level().currentRoomName());
                assertEquals("HEALER", state());
                assertFalse(game.isGameStarted(), "the game is paused while a piece is open");
                answerHealer();
            }
        }
        assertEquals(room, level().currentRoomName());
        return opened;
    }

    @Test void theWitchOpensOnEnteringTheTrapCourseAndTheFireOnEnteringTheRouteRoomEachOnceAndSavedAtOnce() throws Exception {
        build(HZ); start(true);
        assertFalse(progress.witchTaleTold(), "New Game clears both");
        assertFalse(progress.fireTaleTold());
        assertEquals(java.util.List.of(), walkTo(ESCALATORS), "nothing opens in rooms 1 to 3");
        assertEquals(java.util.List.of("TALE_WITCH@" + TRAPS), walkTo(TRAPS));
        assertTrue(progress.witchTaleTold(), "written when the piece opens");
        assertFalse(progress.fireTaleTold());
        assertFalse(fairyTwinkles(SETTLE_SECONDS), "closing the witch piece plays no fairy twinkle");
        assertEquals(java.util.List.of("TALE_FIRE@" + ROUTE), walkTo(ROUTE), "the lever, spider, bramble and climb rooms in between open nothing");
        assertTrue(progress.fireTaleTold());
        assertFalse(progress.firstDeathTold(), "a piece does not use up the first-death line");
    }

    @Test void neitherPieceIsToldAgainAfterADeathRestartLevelOrAnotherEntry() throws Exception {
        build(HZ); start(true);
        walkTo(ROUTE); // both told on the way
        HealerDialogue first = dieAndRebuild(true);
        assertEquals(HealerDialogue.Kind.FIRST_DEATH, first.kind(), "the death rebuild opens the first-death line, never a piece");
        assertNull(dieAndRebuild(true), "nor a piece on a later death");
        call("restartLevel"); call("loadLevel"); call("beginLevelPlay");
        assertEquals("PLAYING", state());
        assertEquals(java.util.List.of(), walkTo(ROUTE), "Restart Level replays the rooms and tells nothing told");
        assertEquals(java.util.List.of(), walkTo(ROUTE));
        build(HZ); start(false); // closed and Continue
        assertEquals(java.util.List.of(), walkTo(ROUTE), "Continue never repeats a piece the run has told");
    }

    @Test void restartLevelBeforeAPieceWasToldStillTellsItWhenTheRoomIsEnteredAgain() throws Exception {
        build(HZ); start(true);
        walkTo(ESCALATORS);
        call("restartLevel"); call("loadLevel"); call("beginLevelPlay");
        assertFalse(progress.witchTaleTold(), "Restart Level is not a telling");
        assertEquals(java.util.List.of("TALE_WITCH@" + TRAPS), walkTo(TRAPS));
    }

    @Test void continueTellsOnlyWhatTheSaveHasNotToldAndALegacySaveTellsNothing() throws Exception {
        build(HZ);
        progress.save(LEVEL); // no keys: a save from before the tales
        assertTrue(progress.witchTaleTold() && progress.fireTaleTold());
        start(false);
        assertEquals(java.util.List.of(), walkTo(ROUTE), "a legacy save counts as told");

        build(HZ);
        progress.setWitchTaleTold(true); progress.setFireTaleTold(true);
        start(false);
        assertEquals(java.util.List.of(), walkTo(ROUTE), "Continue into forest-1 with both saved told opens neither");

        build(HZ);
        progress.setWitchTaleTold(true); progress.setFireTaleTold(false); // closed after the witch, before the fire
        start(false);
        assertEquals(java.util.List.of("TALE_FIRE@" + ROUTE), walkTo(ROUTE), "only the fire is left");
        build(HZ); start(false);
        assertEquals(java.util.List.of(), walkTo(ROUTE), "and it was saved the moment it opened");
    }

    /** #995: the dens' piece opens once on entering forest-teeth in forest-3 after a New Game, is saved at once, and Continue never repeats it. */
    @Test void theDenPieceOpensOnEnteringForestTeethOnceAndSavedAtOnce() throws Exception {
        int forestThree = KimeriaGame.levelNames().indexOf("forest-3");
        build(HZ); start(forestThree, true);
        assertFalse(progress.denTaleTold(), "New Game clears it");
        assertEquals(java.util.List.of("TALE_DEN@forest-teeth"), walkTo("forest-teeth"), "the one piece of forest-3's walk to its first den");
        assertTrue(progress.denTaleTold(), "written when the piece opens");
        build(HZ); start(forestThree, false);
        assertEquals(java.util.List.of(), walkTo("forest-teeth"), "Continue never repeats it");
        build(HZ); start(forestThree, true); // New Game: a new run
        assertEquals(java.util.List.of("TALE_DEN@forest-teeth"), walkTo("forest-teeth"));
    }

    /** #994: the tablet's piece opens once on entering forest-flight, the room before the guardian, after a New Game, is saved at once, and Continue never repeats it. */
    @Test void theTabletPieceOpensOnEnteringForestFlightOnceAndSavedAtOnce() throws Exception {
        int forestFour = KimeriaGame.levelNames().indexOf("forest-4");
        build(HZ); start(forestFour, true);
        assertFalse(progress.tabletTaleTold(), "New Game clears it");
        assertEquals(java.util.List.of("TALE_TABLET@forest-flight"), walkTo("forest-flight"), "the one piece of forest-4's walk to the guardian's door");
        assertTrue(progress.tabletTaleTold(), "written when the piece opens");
        build(HZ); start(forestFour, false);
        assertEquals(java.util.List.of(), walkTo("forest-flight"), "Continue never repeats it");
        build(HZ); start(forestFour, true); // New Game: a new run
        assertEquals(java.util.List.of("TALE_TABLET@forest-flight"), walkTo("forest-flight"));
    }

    @Test void aNewGameAfterAContinueTellsBothAgain() throws Exception {
        build(HZ); start(true);
        walkTo(ROUTE);
        build(HZ); start(true); // New Game: a new run
        assertEquals(java.util.List.of("TALE_WITCH@" + TRAPS, "TALE_FIRE@" + ROUTE), walkTo(ROUTE));
    }

    /** No piece opens inside a room: only at the black of a room change, after the new room is built, never in the frames of play. */
    @Test void aPieceOpensAtTheBlackOfTheRoomChangeAndNeverInsideARoom() throws Exception {
        build(HZ); start(true);
        walkTo(ESCALATORS);
        frames(10 * HZ); // a long time in the room with both pieces untold, hero standing
        assertNull(healer(), "nothing opens inside a room");
        assertEquals("PLAYING", state());
        Level level = level();
        RoomFade fade = (RoomFade) get("roomFade");
        Player leaver = player();
        leaver.position.set(level.portal().centreX() - leaver.size.x / 2, level.portal().centreY() - leaver.size.y / 2);
        harness.held.add(Input.Keys.RIGHT); harness.held.add(Input.Keys.D);
        int opened = -1;
        for (int f = 0; f < MAX_SECONDS * HZ && opened < 0; f++) {
            frame();
            if (healer() != null) opened = f;
            else assertEquals(ESCALATORS, level.currentRoomName(), "still the old room until the switch");
        }
        harness.held.clear();
        assertTrue(opened > 0, "the piece opened on the room change");
        assertEquals(HealerDialogue.Kind.TALE_WITCH, healer().kind());
        assertEquals(TRAPS, level.currentRoomName(), "after the room is built");
        assertTrue(fade.dark(), "under the black of the room fade");
        assertNotSame(leaver, player(), "with the hero of the new room");
        assertEquals("HEALER", state());
        assertFalse(game.isGameStarted());
        assertEquals(0f, healer().threadTied(), "no thread yet: the first death has not been told");
        answerHealer();
        assertTrue(game.isGameStarted());
        for (int f = 0; f < MAX_SECONDS * HZ && fade.active(); f++) frame();
        assertFalse(fade.active(), "the fade resumes and ends after the piece");
        Player hero = player();
        float startX = hero.position.x;
        harness.held.add(Input.Keys.RIGHT); harness.held.add(Input.Keys.D);
        frames(HZ);
        harness.held.clear();
        assertTrue(hero.position.x > startX, "control is back");
        assertNull(healer());
    }

    @Test void theFairyPieceOpensOnceAtTheStartOfANewGameAndNothingElseOpensBeforeTheFirstJump() throws Exception {
        build(HZ);
        Class<?> data = Class.forName(KimeriaGame.class.getName() + "$StartData");
        Constructor<?> make = data.getDeclaredConstructor(int.class, int.class, boolean.class); make.setAccessible(true);
        Method startGame = KimeriaGame.class.getDeclaredMethod("startGame", data); startGame.setAccessible(true);
        startGame.invoke(game, make.newInstance(KimeriaGame.levelNames().indexOf("forest-0"), 0, true));
        call("loadLevel"); call("beginLevelPlay");
        assertEquals("HEALER", state());
        assertEquals(HealerDialogue.Kind.TALE_FAIRY, healer().kind());
        assertEquals(0f, healer().threadTied(), "the thread is tied by the first death, so none yet");
        assertFalse(progress.witchTaleTold(), "the witch and the fire wait for forest-1");
        answerHealer();
        frames(3 * HZ);
        assertNull(healer(), "nothing else opens");
        harness.held.add(Input.Keys.SPACE); harness.held.add(Input.Keys.W); harness.held.add(Input.Keys.UP);
        frames(HZ / 2); // the first jump
        harness.held.clear();
        assertNull(healer(), "nor with the first jump");
        assertEquals("PLAYING", state());
    }

    // ---- #763, D183: the healer's offer to send Edgard back after deaths in the boss fight without the elixir ----

    private Level level() throws Exception { return (Level) get("level"); }

    private void choose(HealerDialogue.Choice choice) throws Exception {
        Method choose = KimeriaGame.class.getDeclaredMethod("chooseHealer", HealerDialogue.Choice.class); choose.setAccessible(true);
        choose.invoke(game, choice);
    }

    /** Walks a New-Game-free run on forest-4 to the pre-boss healer, then fights: the fight is committed and the boss room is entered. */
    private void enterTheFight() throws Exception {
        build(HZ); start(BOSS_LEVEL, false);
        Method enter = KimeriaGame.class.getDeclaredMethod("enterNextRoom"); enter.setAccessible(true);
        enterUntilHealer(enter);
        assertEquals(HealerDialogue.Kind.PRE_BOSS, healer().kind());
        choose(HealerDialogue.Choice.FIGHT); // the fight is committed
        for (int f = 0; f < MAX_SECONDS * HZ && level().boss() == null; f++) frame();
        assertNotNull(level().boss(), "the boss room is entered under the fade");
        RoomFade fade = (RoomFade) get("roomFade");
        for (int f = 0; f < MAX_SECONDS * HZ && fade.active(); f++) frame();
    }

    /** Frames until the fade of the last death is over and the hero has the room (the boss has hardly stirred). */
    private void waitForTheFadeIn() throws Exception {
        RoomFade fade = (RoomFade) get("deathFade");
        for (int f = 0; f < MAX_SECONDS * HZ && (fade.active() || healer() != null); f++) frame();
    }

    /** One death in the boss room (a hit, or a pit when {@code hit} is false), run to the rebuilt room; returns the dialogue it opened, or null. */
    private HealerDialogue dieInTheBossRoom(boolean hit) throws Exception {
        Player dying = player();
        die(hit);
        for (int f = 0; f < MAX_SECONDS * 2 * HZ && player() == dying; f++) frame();
        assertNotSame(dying, player(), "the room was rebuilt");
        HealerDialogue opened = healer();
        if (opened == null) waitForTheFadeIn();
        return opened;
    }

    /** Dies until the fight's counter reads {@code deaths} (the boss may add one of its own; the counter is the truth). */
    private void dieUntil(int deaths) throws Exception {
        for (int guard = 0; guard < 4 * deaths && level().bossRetryOffers().deaths() < deaths; guard++)
            assertNull(dieInTheBossRoom(guard % 2 == 0), "no offer before death " + deaths);
        assertEquals(deaths, level().bossRetryOffers().deaths());
    }

    private void readTheOffer() throws Exception {
        HealerDialogue offer = healer();
        assertEquals(HealerDialogue.Kind.BOSS_RETRY, offer.kind());
        assertEquals("HEALER", state());
        offer.setInstantText(true);
        offer.update(HealerDialogue.OPEN_SECONDS);
        assertNull(offer.advance(Language.ENGLISH));
        assertNull(offer.advance(Language.ENGLISH));
        assertTrue(offer.choosing());
        assertEquals(java.util.List.of(HealerDialogue.Choice.GATHER, HealerDialogue.Choice.FIGHT_ON), offer.choices());
    }

    @Test void theTenthDeathInTheFightOpensTheOfferAfterTheFadeAndFightOnKeepsTheLock() throws Exception {
        enterTheFight();
        Level level = level();
        dieUntil(9);
        assertNull(healer(), "nine deaths: nothing yet");
        HealerDialogue offer = dieInTheBossRoom(true);
        assertNotNull(offer, "the tenth death opens the healer, at the black of the death fade");
        readTheOffer();
        assertTrue(((RoomFade) get("deathFade")).dark(), "opened under the black, as the first-death line is");
        choose(HealerDialogue.Choice.FIGHT_ON);
        assertEquals("PLAYING", state());
        assertNull(healer());
        assertEquals(1, level.bossRetryOffers().refusals());
        assertNotNull(level().boss(), "he stays in the boss room");
        waitForTheFadeIn();
        dieUntil(14);
        assertNull(healer(), "14 of the 15 after the refusal");
        assertNotNull(dieInTheBossRoom(false), "the 15th after the refusal, a pit this time, opens it again");
        readTheOffer();
    }

    @Test void acceptingSendsEdgardToTheFirstRoomWithTheLockLiftedAndTheCountStartsAgain() throws Exception {
        enterTheFight();
        dieUntil(9);
        assertNotNull(dieInTheBossRoom(true));
        readTheOffer();
        Player before = player();
        choose(HealerDialogue.Choice.GATHER);
        assertNotSame(before, player(), "a fresh hero in the first room");
        assertEquals("PLAYING", state());
        assertNull(healer());
        assertNull(level().boss(), "the boss room is left");
        assertEquals("forest-hush", level().currentRoomName(), "the way back (#959): with no ingredient and no coin held, it reaches the first room");
        assertEquals(HUSH_X + 8, player().position.x, 1f, "the first entrance (forest-hush starts at x 3208)");
        assertEquals(0, level().bossRetryOffers().deaths());
        assertEquals(0, level().bossRetryOffers().refusals());
        waitForTheFadeIn();
        frames(HZ);
        // The usual pre-boss meeting is ahead again, and a hero who fights without the elixir starts the count again from 10.
        Method enter = KimeriaGame.class.getDeclaredMethod("enterNextRoom"); enter.setAccessible(true);
        enterUntilHealer(enter);
        assertEquals(HealerDialogue.Kind.PRE_BOSS, healer().kind(), "the fight lock is lifted: the healer is met again");
        choose(HealerDialogue.Choice.FIGHT);
        for (int f = 0; f < MAX_SECONDS * HZ && level().boss() == null; f++) frame();
        RoomFade fade = (RoomFade) get("roomFade");
        for (int f = 0; f < MAX_SECONDS * HZ && fade.active(); f++) frame();
        dieUntil(9);
        assertNull(healer());
        assertNotNull(dieInTheBossRoom(true), "again at the tenth");
        readTheOffer();
    }

    @Test void deathsWithTheElixirDrunkNeverCountAndRestartLevelStartsTheCountAgain() throws Exception {
        enterTheFight();
        ((ArtifactInventory) get("artifacts")).drinkBossElixir("forest-4");
        for (int death = 0; death < 12; death++) assertNull(dieInTheBossRoom(death % 2 == 0));
        assertEquals(0, level().bossRetryOffers().deaths(), "the elixir is drunk");
        ((ArtifactInventory) get("artifacts")).endBossElixir("forest-4");
        dieUntil(3);
        call("restartLevel"); call("loadLevel"); call("beginLevelPlay");
        assertEquals(0, level().bossRetryOffers().deaths(), "Restart Level starts a new level and a new count");
        assertEquals(0, level().bossRetryOffers().refusals());
    }

    private int coins() throws Exception { return (int) get("coinsCollected"); }

    private void updateHealer() throws Exception {
        Method update = KimeriaGame.class.getDeclaredMethod("updateHealer", float.class); update.setAccessible(true);
        update.invoke(game, step);
    }

    @Test void acceptingAfterAPitDeathSendsEdgardToTheFirstRoomWithNoBlackFade() throws Exception {
        enterTheFight();
        dieUntil(9);
        assertNotNull(dieInTheBossRoom(false), "the tenth death is a pit: the offer opens at the frame boundary");
        readTheOffer();
        assertFalse(((RoomFade) get("deathFade")).dark(), "a pit has no black fade: the hero arrives after a reset");
        Player before = player();
        choose(HealerDialogue.Choice.GATHER);
        assertNotSame(before, player());
        assertEquals("PLAYING", state());
        assertNull(healer());
        assertNull(level().boss(), "the boss room is left");
        assertEquals("forest-hush", level().currentRoomName(), "the way back (#959): with no ingredient and no coin held, it reaches the first room");
        assertEquals(HUSH_X + 8, player().position.x, 1f, "the first entrance (forest-hush starts at x 3208)");
        assertFalse(((RoomFade) get("deathFade")).dark());
        frames(HZ);
        Method enter = KimeriaGame.class.getDeclaredMethod("enterNextRoom"); enter.setAccessible(true);
        enterUntilHealer(enter);
        assertEquals(HealerDialogue.Kind.PRE_BOSS, healer().kind(), "the fight lock is lifted: the healer is met again");
    }

    @Test void aDeathInTheFirstRoomAfterAcceptingKeepsTheCoinsAndDoesNotRollBackToTheBossRoomValue() throws Exception {
        build(HZ); start(BOSS_LEVEL, false);
        set("coinsCollected", 7); set("roomStartCoins", 7); // secured loot before the boss
        Method enter = KimeriaGame.class.getDeclaredMethod("enterNextRoom"); enter.setAccessible(true);
        enterUntilHealer(enter);
        assertEquals(HealerDialogue.Kind.PRE_BOSS, healer().kind());
        choose(HealerDialogue.Choice.FIGHT);
        for (int f = 0; f < MAX_SECONDS * HZ && level().boss() == null; f++) frame();
        RoomFade fade = (RoomFade) get("roomFade");
        for (int f = 0; f < MAX_SECONDS * HZ && fade.active(); f++) frame();
        assertEquals(7, coins());
        set("coinsCollected", 11); // picked up in the boss room, not secured
        dieUntil(9);
        assertNotNull(dieInTheBossRoom(true));
        readTheOffer();
        assertEquals(7, coins(), "the unsecured boss-room pickups rolled back with the death");
        choose(HealerDialogue.Choice.GATHER);
        assertEquals(7, coins(), "the loot kept is the secured loot");
        assertEquals(7, (int) get("roomStartCoins"), "the first room starts from it");
        waitForTheFadeIn();
        set("coinsCollected", 9); // two coins picked up in the first room
        Player dying = player();
        die(true);
        for (int f = 0; f < MAX_SECONDS * 2 * HZ && player() == dying; f++) frame();
        assertNotSame(dying, player(), "the first room was rebuilt");
        assertEquals(7, coins(), "back to the value at the room's start, not the boss-room value and not the level start");
        assertEquals(7, (int) get("roomStartCoins"));
    }

    @Test void restartLevelWhileTheOfferIsOpenLeavesACleanLevelAndANewCount() throws Exception {
        enterTheFight();
        dieUntil(9);
        assertNotNull(dieInTheBossRoom(true));
        readTheOffer();
        call("restartLevel");
        assertNull(healer(), "the offer is gone with the old level");
        assertEquals("LOADING", state());
        assertFalse((boolean) get("pausedHealer"));
        call("loadLevel"); call("beginLevelPlay");
        assertEquals("PLAYING", state());
        assertNull(level().boss(), "the level starts at its first room, the fight lock is not carried over");
        assertEquals(0, level().bossRetryOffers().deaths());
        assertEquals(0, level().bossRetryOffers().refusals());
        frames(HZ);
        assertNull(healer());
    }

    @Test void pausingOverTheOfferAndRestartingLevelFromThePauseMenuLeavesACleanState() throws Exception {
        enterTheFight();
        dieUntil(9);
        assertNotNull(dieInTheBossRoom(true));
        readTheOffer();
        harness.pressed.add(Input.Keys.ESCAPE);
        updateHealer();
        harness.pressed.clear();
        assertEquals("PAUSED", state());
        assertTrue((boolean) get("pausedHealer"));
        call("restartLevel");
        assertNull(healer());
        assertFalse((boolean) get("pausedHealer"));
        call("loadLevel"); call("beginLevelPlay");
        assertEquals("PLAYING", state());
        assertNull(level().boss());
        assertEquals(0, level().bossRetryOffers().deaths());
        assertEquals(0, level().bossRetryOffers().refusals());
    }

    @Test void pausingOverTheOfferAndResumingBringsTheSameOfferBack() throws Exception {
        enterTheFight();
        dieUntil(9);
        assertNotNull(dieInTheBossRoom(true));
        readTheOffer();
        HealerDialogue offer = healer();
        int deaths = level().bossRetryOffers().deaths(), refusals = level().bossRetryOffers().refusals();
        harness.pressed.add(Input.Keys.ESCAPE);
        updateHealer();
        harness.pressed.clear();
        assertEquals("PAUSED", state());
        call("resumeGame");
        assertEquals("PAUSED", state(), "the page turns back into the conversation first (D326)");
        frames((int) Math.ceil(PauseBook.SECONDS / step) + 1);
        assertEquals("HEALER", state());
        assertSame(offer, healer(), "the offer waits as it was");
        assertEquals(deaths, level().bossRetryOffers().deaths(), "the count was not touched by the pause");
        assertEquals(refusals, level().bossRetryOffers().refusals());
    }
}
