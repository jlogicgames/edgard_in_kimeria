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
import com.jlogicsoftware.kimeria.ui.FairyGuide;
import com.jlogicsoftware.kimeria.ui.HealerDialogue;
import com.jlogicsoftware.kimeria.ui.Overlay;
import com.jlogicsoftware.kimeria.ui.TouchControls;
import com.jlogicsoftware.kimeria.world.Level;
import com.jlogicsoftware.kimeria.world.RoomFade;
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
    private static final int HZ = 60, FAST_HZ = 144;
    private static final int HIT_CONTROL_FRAMES = 58, PIT_CONTROL_FRAMES = 25, BEFORE_HIT_CONTROL_FRAMES = 67;
    /** forest-1: no tutorial tale opens on a new run there, so the first death is the first dialogue. */
    private static final int LEVEL = 1;
    /** forest-2: its pre-boss healer offers the collection return. */
    private static final int BOSS_LEVEL = KimeriaGame.levelNames().indexOf("forest-2");
    private static final int MAX_ROOMS = 10;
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

    @Test void aCollectionReturnIsNotADeathAndLeavesTheLineUntold() throws Exception {
        build(HZ); start(BOSS_LEVEL, true);
        Method enter = KimeriaGame.class.getDeclaredMethod("enterNextRoom"); enter.setAccessible(true);
        for (int room = 0; room < MAX_ROOMS && healer() == null; room++) enter.invoke(game);
        assertNotNull(healer(), "the pre-boss healer meeting opened");
        assertEquals(HealerDialogue.Kind.PRE_BOSS, healer().kind());
        Method choose = KimeriaGame.class.getDeclaredMethod("chooseHealer", HealerDialogue.Choice.class); choose.setAccessible(true);
        Player before = player();
        choose.invoke(game, HealerDialogue.Choice.RETURN);
        assertNotSame(before, player(), "returned to the first entrance with a fresh hero");
        assertEquals("PLAYING", state());
        frames(Math.round(SETTLE_SECONDS / step));
        assertNull(healer(), "a collection return opens no first-death line");
        assertFalse(progress.firstDeathTold(), "and does not use it up");
        HealerDialogue first = dieAndRebuild(true);
        assertNotNull(first, "the first real death after it still opens the line");
        assertEquals(HealerDialogue.Kind.FIRST_DEATH, first.kind());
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

    /** D82: the fairy arrives once, with the start tale. A New Game on forest-0 opens the tale; closing it starts her twinkle. */
    @Test void closingTheStartTaleStartsTheFairysArrival() throws Exception {
        build(HZ);
        Class<?> data = Class.forName(KimeriaGame.class.getName() + "$StartData");
        Constructor<?> make = data.getDeclaredConstructor(int.class, int.class, boolean.class); make.setAccessible(true);
        Method startGame = KimeriaGame.class.getDeclaredMethod("startGame", data); startGame.setAccessible(true);
        startGame.invoke(game, make.newInstance(KimeriaGame.levelNames().indexOf("forest-0"), 0, true));
        call("loadLevel"); call("beginLevelPlay");
        assertEquals(HealerDialogue.Kind.TUTORIAL_START, healer().kind());
        answerHealer();
        assertTrue(fairyTwinkles(SETTLE_SECONDS), "closing the start tale plays her arrival twinkle");
    }

    /** D82 with D81: the first-death line shares the start tale's CONTINUE path, but closing it does not replay her arrival. */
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

    // ---- #763, D183: the healer's offer to send Edgard back after deaths in the boss fight without the elixir ----

    private Level level() throws Exception { return (Level) get("level"); }

    private void choose(HealerDialogue.Choice choice) throws Exception {
        Method choose = KimeriaGame.class.getDeclaredMethod("chooseHealer", HealerDialogue.Choice.class); choose.setAccessible(true);
        choose.invoke(game, choice);
    }

    /** Walks a New-Game-free run on forest-2 to the pre-boss healer, then fights: the fight is committed and the boss room is entered. */
    private void enterTheFight() throws Exception {
        build(HZ); start(BOSS_LEVEL, false);
        Method enter = KimeriaGame.class.getDeclaredMethod("enterNextRoom"); enter.setAccessible(true);
        for (int room = 0; room < MAX_ROOMS && healer() == null; room++) enter.invoke(game);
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
        assertEquals(34f, player().position.x, 1f, "the first entrance");
        assertEquals(0, level().bossRetryOffers().deaths());
        assertEquals(0, level().bossRetryOffers().refusals());
        waitForTheFadeIn();
        frames(HZ);
        // The usual pre-boss meeting is ahead again, and a hero who fights without the elixir starts the count again from 10.
        Method enter = KimeriaGame.class.getDeclaredMethod("enterNextRoom"); enter.setAccessible(true);
        for (int room = 0; room < MAX_ROOMS && healer() == null; room++) enter.invoke(game);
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
        ((ArtifactInventory) get("artifacts")).drinkBossElixir("forest-2");
        for (int death = 0; death < 12; death++) assertNull(dieInTheBossRoom(death % 2 == 0));
        assertEquals(0, level().bossRetryOffers().deaths(), "the elixir is drunk");
        ((ArtifactInventory) get("artifacts")).endBossElixir("forest-2");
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
        assertEquals(34f, player().position.x, 1f, "the first entrance");
        assertFalse(((RoomFade) get("deathFade")).dark());
        frames(HZ);
        Method enter = KimeriaGame.class.getDeclaredMethod("enterNextRoom"); enter.setAccessible(true);
        for (int room = 0; room < MAX_ROOMS && healer() == null; room++) enter.invoke(game);
        assertEquals(HealerDialogue.Kind.PRE_BOSS, healer().kind(), "the fight lock is lifted: the healer is met again");
    }

    @Test void aDeathInTheFirstRoomAfterAcceptingKeepsTheCoinsAndDoesNotRollBackToTheBossRoomValue() throws Exception {
        build(HZ); start(BOSS_LEVEL, false);
        set("coinsCollected", 7); set("roomStartCoins", 7); // secured loot before the boss
        Method enter = KimeriaGame.class.getDeclaredMethod("enterNextRoom"); enter.setAccessible(true);
        for (int room = 0; room < MAX_ROOMS && healer() == null; room++) enter.invoke(game);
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
        assertEquals("HEALER", state());
        assertSame(offer, healer(), "the offer waits as it was");
        assertEquals(deaths, level().bossRetryOffers().deaths(), "the count was not touched by the pause");
        assertEquals(refusals, level().bossRetryOffers().refusals());
    }
}
