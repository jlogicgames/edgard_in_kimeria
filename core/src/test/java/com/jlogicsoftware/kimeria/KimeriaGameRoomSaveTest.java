package com.jlogicsoftware.kimeria;

import com.badlogic.gdx.backends.headless.HeadlessPreferences;
import com.badlogic.gdx.files.FileHandle;
import com.jlogicsoftware.kimeria.entity.enemy.Enemy;
import com.jlogicsoftware.kimeria.entity.items.Collectable;
import com.jlogicsoftware.kimeria.entity.items.ItemType;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.ui.HealerDialogue;
import com.jlogicsoftware.kimeria.ui.TaleSpreads;
import com.jlogicsoftware.kimeria.world.Level;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Saving in every room and the Forest's purse (D226, D227) on the real game, levels and preferences file: {@link #quitAndContinue} throws
 * the game away and starts a new one on the same file, as closing the window or the tab does.
 */
class KimeriaGameRoomSaveTest {
    private static final int FOREST_1 = 1, FOREST_2 = 2, PRICE = 6;

    @TempDir Path directory;
    private final HeadlessLevelHarness harness = new HeadlessLevelHarness();
    private KimeriaGame game;
    private SavedProgress progress;
    private HeadlessPreferences prefs;

    private void set(String name, Object value) throws Exception { Field f = KimeriaGame.class.getDeclaredField(name); f.setAccessible(true); f.set(game, value); }
    private Object get(String name) throws Exception { Field f = KimeriaGame.class.getDeclaredField(name); f.setAccessible(true); return f.get(game); }
    private void call(String name) throws Exception { Method m = KimeriaGame.class.getDeclaredMethod(name); m.setAccessible(true); m.invoke(game); }
    private Level level() throws Exception { return (Level) get("level"); }
    private String room() throws Exception { return level().currentRoomName(); }
    private RangedStock stock() throws Exception { return (RangedStock) get("rangedStock"); }

    /** A new process on the same preferences file. */
    private void boot() throws Exception {
        game = new KimeriaGame(false);
        prefs = new HeadlessPreferences(new FileHandle(directory.resolve("save.xml").toFile()));
        progress = new SavedProgress(prefs, KimeriaGame.levelNames().size());
        set("assets", harness.assets());
        set("playSounds", false);
        set("savedProgress", progress);
        call("buildMenus");
    }

    @BeforeEach void setUp() throws Exception { harness.setUp(); boot(); }
    @AfterEach void restore() { harness.restoreGlobals(); }

    private void play() throws Exception { call("loadLevel"); call("beginLevelPlay"); }

    private void quitAndContinue() throws Exception {
        boot();
        assertTrue(progress.exists());
        call("continueGame");
        play();
    }

    /** A run that stands at the first room of {@code index}, reached by Continue from a save of the level's start. */
    private void startAt(int index) throws Exception {
        progress.save(index);
        call("continueGame");
        play();
    }

    private void walkTo(String room) throws Exception {
        while (!room.equals(room())) call("enterNextRoom");
    }

    private List<Collectable> collectables(ItemType type) throws Exception {
        return level().objects.stream().filter(Collectable.class::isInstance).map(Collectable.class::cast).filter(c -> c.type() == type).toList();
    }

    private int take(ItemType type) throws Exception {
        List<Collectable> found = collectables(type);
        for (Collectable c : found) c.collideWithPlayer();
        return found.size();
    }

    private void choose(HealerDialogue.Choice choice) throws Exception {
        Method m = KimeriaGame.class.getDeclaredMethod("chooseHealer", HealerDialogue.Choice.class);
        m.setAccessible(true);
        m.invoke(game, choice);
    }

    private void die() throws Exception {
        Method m = KimeriaGame.class.getDeclaredMethod("rebuildRoom", boolean.class);
        m.setAccessible(true);
        m.invoke(game, false);
    }

    /** Through forest-fork's portal to its side room, taking the Mushroom, and back (D205). */
    private void mushroomTrip() throws Exception {
        enterDen();
        assertEquals(1, take(ItemType.MUSHROOM));
        Level level = level();
        standIn(level, level.roomLayout.rooms.get(level.roomLayout.decoyNamed("forest-fork-den").sideRoom()).exit());
        level.beginLeaving();
        call("enterNextRoom");
        assertEquals("forest-fork", room());
    }

    private void enterDen() throws Exception {
        Level level = level();
        standIn(level, level.roomLayout.decoyNamed("forest-fork-den").rect());
        level.beginLeaving();
        assertTrue(level.decoyLeaving());
        call("enterNextRoom");
        assertTrue(level.inSideRoom());
    }

    private static void standIn(Level level, com.badlogic.gdx.math.Rectangle r) {
        level.player.position.set(r.x + r.width / 2 - Player.BODY_OFFSET_X - Player.BODY_WIDTH / 2f, r.y + r.height / 2 - Player.BODY_OFFSET_Y - Player.BODY_HEIGHT / 2f);
    }

    /** Every room of forest-2 up to the fork, everything taken on the way. */
    private void gatherToTheFork() throws Exception {
        while (!"forest-fork".equals(room())) {
            take(ItemType.COIN);
            take(ItemType.BAT);
            call("enterNextRoom");
        }
    }

    @Test void everyRoomOfEveryLevelIsWhereAContinueLands() throws Exception {
        for (int index = 0; index < KimeriaGame.levelNames().size(); index++) {
            startAt(index);
            set("gameStarted", true);
            for (boolean more = true; more; ) {
                String here = room();
                assertEquals(here, progress.room().room());
                String at = level().player.position.toString();
                quitAndContinue();
                assertEquals(index, get("currentLevelIndex"));
                assertEquals(here, room());
                assertEquals(at, level().player.position.toString(), "at that room's start: " + here);
                more = level().hasNextRoom();
                if (level().healerAhead()) { call("enterNextRoom"); choose(HealerDialogue.Choice.FIGHT); }
                if (more) call("enterNextRoom");
            }
            prefs.clear(); prefs.flush(); boot();
        }
    }

    @Test void aNewGameIsSavedInItsFirstRoomAndTellsTheFairyPieceAgain() throws Exception {
        Method start = KimeriaGame.class.getDeclaredMethod("startGame", Class.forName("com.jlogicsoftware.kimeria.KimeriaGame$StartData"));
        start.setAccessible(true);
        var data = Class.forName("com.jlogicsoftware.kimeria.KimeriaGame$StartData").getDeclaredConstructors()[0];
        data.setAccessible(true);
        start.invoke(game, data.newInstance(0, 0, true));
        play();
        assertEquals(0, progress.nextLevelIndex());
        quitAndContinue();
        assertEquals(1, level().currentRoomNumber());
        assertEquals(HealerDialogue.Kind.TALE_FAIRY, ((HealerDialogue) get("healer")).kind());
        set("gameStarted", true);
        call("enterNextRoom");
        quitAndContinue();
        assertEquals(2, level().currentRoomNumber());
        assertNull(get("healer"), "further in it is not told again");
    }

    @Test void whatTheLastRoomChangeSecuredStaysAndTheRestIsLostAndNothingIsTakenTwice() throws Exception {
        startAt(FOREST_2);
        int first = take(ItemType.COIN);
        assertTrue(stock().spend());
        call("enterNextRoom"); // forest-walls
        take(ItemType.BAT); // in the room that is left: provisional
        assertTrue(stock().spend());
        quitAndContinue();
        assertEquals("forest-walls", room());
        assertEquals(first, game.coinsCollected());
        assertEquals(RangedStock.CAPACITY - 1, stock().count(), "the fireballs as the room was entered");
        assertTrue(game.artifacts().items().isEmpty());
        assertEquals(1, collectables(ItemType.BAT).size(), "back in its place");
        take(ItemType.BAT);
        call("enterNextRoom");
        quitAndContinue();
        quitAndContinue(); // twice in a row changes nothing
        assertTrue(game.artifacts().hasIngredient(ItemType.BAT));
        assertEquals(first, game.coinsCollected());
        gatherToTheFork();
        call("enterNextRoom"); // the healer
        choose(HealerDialogue.Choice.RETURN);
        assertEquals("forest-entry", room());
        quitAndContinue();
        assertEquals("forest-entry", room(), "the collection trip is saved as it begins");
        assertTrue(collectables(ItemType.COIN).isEmpty(), "no coin of an earlier room is there again");
        call("enterNextRoom");
        assertTrue(collectables(ItemType.BAT).isEmpty());
        assertEquals(PRICE, game.coinsCollected());
    }

    @Test void killedMonstersOfTheRoomsBehindStayDeadAndTheLoadedRoomsOwnAreAlive() throws Exception {
        startAt(FOREST_2);
        Enemy<?> killed = level().objects.stream().filter(Enemy.class::isInstance).map(o -> (Enemy<?>) o)
            .filter(e -> !(e instanceof com.jlogicsoftware.kimeria.entity.enemy.Bat)).findFirst().orElseThrow();
        long before = enemies();
        killed.collidedWithActor(true);
        walkTo("forest-fork");
        quitAndContinue();
        call("enterNextRoom"); // the healer
        choose(HealerDialogue.Choice.RETURN);
        assertEquals(before - 1, enemies());
        die();
        assertEquals(before - 1, enemies());
    }

    private long enemies() throws Exception {
        return level().objects.stream().filter(Enemy.class::isInstance).count();
    }

    @Test void aDeathAfterAContinueIsADeathInThatRoom() throws Exception {
        startAt(FOREST_2);
        take(ItemType.COIN);
        walkTo("forest-canopy");
        quitAndContinue();
        int held = game.coinsCollected();
        assertTrue(take(ItemType.COIN) > 0);
        assertTrue(stock().spend());
        die();
        assertEquals("forest-canopy", room());
        assertEquals(held, game.coinsCollected(), "this room's coins roll back");
        assertEquals(RangedStock.CAPACITY, stock().count());
        assertFalse(collectables(ItemType.COIN).isEmpty());
    }

    @Test void restartLevelAfterAContinueGoesBackToTheLevelsOwnStartAndSavesIt() throws Exception {
        startAt(FOREST_1);
        walkTo("forest-1-tree");
        assertEquals(1, take(ItemType.COIN));
        game.loadNextLevel(); // forest-2's start, behind the chapter
        assertEquals(1, progress.room().coins(), "the next level's start is saved at once, with the coin");
        quitAndContinue();
        assertEquals("forest-entry", room());
        assertEquals(1, game.coinsCollected());
        take(ItemType.COIN);
        call("enterNextRoom");
        take(ItemType.BAT);
        call("enterNextRoom");
        quitAndContinue();
        assertEquals(4, game.coinsCollected());
        call("restartLevel");
        play();
        assertEquals("forest-entry", room());
        assertEquals(1, game.coinsCollected());
        assertTrue(game.artifacts().items().isEmpty());
        assertEquals(3, collectables(ItemType.COIN).size());
        quitAndContinue();
        assertEquals("forest-entry", room());
        assertEquals(1, game.coinsCollected());
        assertEquals(3, collectables(ItemType.COIN).size());
    }

    @Test void aPageOfThisLevelIsKeptByAContinueAndDroppedByRestartLevel() throws Exception {
        startAt(FOREST_1);
        walkTo("forest-1-hive");
        assertEquals(1, take(ItemType.PAGE));
        call("enterNextRoom");
        int held = game.artifacts().pagesMask();
        assertNotEquals(0, held);
        quitAndContinue();
        assertEquals(held, game.artifacts().pagesMask());
        assertEquals(held, TaleSpreads.pagesOf(progress.taleMask()));
        call("restartLevel");
        play();
        assertEquals(0, game.artifacts().pagesMask());
        walkTo("forest-1-hive");
        assertEquals(1, collectables(ItemType.PAGE).size());
    }

    @Test void theDenAndTheSideTripKeepWorking() throws Exception {
        startAt(FOREST_2);
        gatherToTheFork();
        enterDen();
        take(ItemType.MUSHROOM);
        quitAndContinue(); // quitting inside the den
        assertEquals("forest-fork", room());
        assertEquals(level().roomLayout.decoyNamed("forest-fork-den").start(), level().player.position, "beside the portal (D205)");
        assertEquals(PRICE, game.coinsCollected(), "with what the fork was entered with");
        assertFalse(game.artifacts().hasIngredient(ItemType.MUSHROOM), "the den's Mushroom was not carried out");
        mushroomTrip();
        quitAndContinue();
        assertEquals("forest-fork", room());
        assertNotEquals(level().roomLayout.decoyNamed("forest-fork-den").start(), level().player.position, "the trip is over: the room's start");
        assertTrue(game.artifacts().hasIngredient(ItemType.MUSHROOM));
        enterDen();
        assertTrue(collectables(ItemType.MUSHROOM).isEmpty(), "and it is not there twice");
    }

    @Test void thePaymentIsNeitherLostNorRepeatedByReloading() throws Exception {
        startAt(FOREST_2);
        gatherToTheFork();
        mushroomTrip();
        call("enterNextRoom");
        choose(HealerDialogue.Choice.BREW);
        assertEquals(0, game.coinsCollected());
        quitAndContinue(); // closed between the payment and the fight: the payment has not happened
        assertEquals("forest-fork", room());
        assertEquals(PRICE, game.coinsCollected());
        assertFalse(game.artifacts().bossElixirActive("forest-2"));
        assertTrue(game.artifacts().hasIngredient(ItemType.BAT) && game.artifacts().hasIngredient(ItemType.MUSHROOM));
        call("enterNextRoom");
        choose(HealerDialogue.Choice.BREW);
        choose(HealerDialogue.Choice.FIGHT);
        call("enterNextRoom");
        for (int i = 0; i < 2; i++) { // the fight begun: paid for good, and the elixir is his
            quitAndContinue();
            assertEquals("forest-boss", room());
            assertEquals(0, game.coinsCollected());
            assertTrue(game.artifacts().items().isEmpty());
            assertTrue(game.artifacts().bossElixirActive("forest-2"));
            assertFalse(level().healerAhead());
            die();
            assertTrue(game.artifacts().bossElixirActive("forest-2"));
        }
        call("restartLevel");
        play();
        assertEquals(0, game.coinsCollected());
        assertFalse(game.artifacts().bossElixirActive("forest-2"));
        assertEquals(3, collectables(ItemType.COIN).size(), "Restart Level gives the level back");
    }

    @Test void theBossWithoutTheElixirCanStillSendHimBackAfterAContinue() throws Exception {
        startAt(FOREST_2);
        gatherToTheFork();
        call("enterNextRoom");
        choose(HealerDialogue.Choice.FIGHT);
        call("enterNextRoom");
        quitAndContinue();
        for (int i = 0; i < 10; i++) level().playerDied();
        assertTrue(level().takeBossRetryOffer(), "deaths in the fight count (D183)");
        set("healer", HealerDialogue.bossRetry(true));
        choose(HealerDialogue.Choice.GATHER);
        quitAndContinue();
        assertEquals("forest-entry", room());
        assertEquals(PRICE, game.coinsCollected());
        assertTrue(collectables(ItemType.COIN).isEmpty());
        walkTo("forest-fork");
        mushroomTrip();
        assertTrue(level().healerAhead());
        call("enterNextRoom");
        assertTrue(level().canBrew());
    }

    @Test void theHealerRemembersTheFirstMeetingAfterAContinue() throws Exception {
        startAt(FOREST_2);
        walkTo("forest-fork");
        call("enterNextRoom");
        choose(HealerDialogue.Choice.RETURN);
        quitAndContinue();
        walkTo("forest-fork");
        assertTrue(level().beginPreBossHealerMeeting());
    }

    @Test void coinsOfTheWholeForestPayAndTheSurplusStays() throws Exception {
        startAt(FOREST_1);
        walkTo("forest-1-tree");
        take(ItemType.COIN);
        game.loadNextLevel();
        call("loadLevel");
        assertEquals("forest-2", level().name);
        gatherToTheFork();
        mushroomTrip();
        assertEquals(PRICE + 1, game.coinsCollected());
        call("enterNextRoom");
        assertTrue(level().canBrew());
        choose(HealerDialogue.Choice.BREW);
        assertEquals(1, game.coinsCollected());
    }

    /** Coins cross every level of the run, which is right only while every level is the Forest: a second stage must decide what the first one's coins buy. */
    @Test void everyLevelIsTheForestAndForestTwoAloneStillHoldsThePrice() throws Exception {
        for (String name : KimeriaGame.levelNames()) assertTrue(name.startsWith("forest-"), name);
        startAt(FOREST_2);
        assertEquals(PRICE, level().coinPrice());
        assertEquals(PRICE, level().forestCoinTotal());
    }

    @Test void anIngredientOfAnEarlierLevelCountsAndSurvivesTheQuit() throws Exception {
        startAt(FOREST_1);
        game.artifacts().collect("forest-1", 1, ItemType.MUSHROOM);
        level().keepPickups();
        game.loadNextLevel();
        quitAndContinue();
        assertTrue(game.artifacts().hasIngredient(ItemType.MUSHROOM));
        call("restartLevel");
        play();
        assertTrue(game.artifacts().hasIngredient(ItemType.MUSHROOM), "Restart Level keeps what came from before it");
    }

    @Test void restartLevelFindsAnEarlierLevelsIngredientAgainAfterItWasPaidAndTheGameQuit() throws Exception {
        startAt(FOREST_1);
        game.artifacts().collect("forest-1", 1, ItemType.MUSHROOM);
        level().keepPickups();
        game.loadNextLevel();
        call("loadLevel");
        gatherToTheFork();
        mushroomTrip();
        call("enterNextRoom");
        choose(HealerDialogue.Choice.BREW);
        assertEquals(List.of(ItemType.MUSHROOM), game.artifacts().items().stream().map(ArtifactInventory.Pickup::type).toList(), "one of each is paid");
        choose(HealerDialogue.Choice.FIGHT);
        call("enterNextRoom");
        quitAndContinue();
        assertEquals(1, game.artifacts().items().size());
        assertTrue(game.artifacts().bossElixirActive("forest-2"));
        call("restartLevel");
        quitAndContinue(); // closed while the level loads: the restart holds
        assertEquals("forest-entry", room());
        assertTrue(game.artifacts().hasIngredient(ItemType.MUSHROOM));
        assertFalse(game.artifacts().bossElixirActive("forest-2"));
    }

    @Test void oldForeignAndBrokenSavesStartTheLevel() throws Exception {
        String lost = RoomSave.levelStart("forest-2", 2, 1, List.of()).encode().replace("forest-2||", "forest-2|no-such-room|").replace("|2|2|", "|2|9|");
        for (String value : new String[]{null, "broken", RoomSave.levelStart("forest-1", 5, 1, List.of()).encode(), lost}) {
            progress.save(FOREST_2);
            if (value != null) { prefs.putString(Settings.KEY_ROOM_SAVE, value); prefs.flush(); }
            quitAndContinue();
            assertEquals("forest-entry", room(), value);
            assertEquals(lost.equals(value) ? 2 : 0, game.coinsCollected(), "a room the map lost: the coins of the level's start, " + value);
            assertEquals(lost.equals(value) ? 1 : RangedStock.CAPACITY, stock().count());
            prefs.clear(); prefs.flush(); boot();
        }
        progress.save(FOREST_2);
        prefs.putInteger(Settings.KEY_ROOM_SAVE, 7);
        prefs.flush();
        assertDoesNotThrow(this::quitAndContinue);
    }

    @Test void clearingTheRunDropsTheRoom() throws Exception {
        startAt(FOREST_2);
        assertNotNull(progress.room());
        progress.clear();
        assertNull(progress.room());
        assertFalse(prefs.contains(Settings.KEY_ROOM_SAVE));
    }
}
