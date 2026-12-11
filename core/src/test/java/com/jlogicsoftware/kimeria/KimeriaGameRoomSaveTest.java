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
    /** The coins of forest-2 (#947): three in the copse's side room and one in the canopy are in hand at the fork, two more lie in the fork's side room. */
    private static final int COPSE_COINS = 3, FORK_DEN_COINS = 2, COINS_AT_THE_FORK = PRICE - FORK_DEN_COINS;
    private static final String COPSE_DEN = "forest-copse-den", FORK_DEN = "forest-fork-den";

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

    /** Through forest-fork's portal to its side room, taking the Mushroom and the two coins, and back (D205). */
    private void mushroomTrip() throws Exception {
        enterDen(FORK_DEN);
        assertEquals(1, take(ItemType.MUSHROOM));
        take(ItemType.COIN);
        leaveDen(FORK_DEN);
        assertEquals("forest-fork", room());
    }

    /** Through forest-copse's portal to its side room, taking the first {@code coins} coins found there, and back. */
    private void copseTrip(int coins) throws Exception {
        enterDen(COPSE_DEN);
        List<Collectable> found = collectables(ItemType.COIN);
        for (int i = 0; i < coins; i++) found.get(i).collideWithPlayer();
        leaveDen(COPSE_DEN);
        assertEquals("forest-copse", room());
    }

    private void enterDen(String den) throws Exception {
        Level level = level();
        standIn(level, level.roomLayout.decoyNamed(den).rect());
        level.beginLeaving();
        assertTrue(level.decoyLeaving());
        call("enterNextRoom");
        assertTrue(level.inSideRoom());
    }

    private void leaveDen(String den) throws Exception {
        Level level = level();
        standIn(level, level.roomLayout.rooms.get(level.roomLayout.decoyNamed(den).sideRoom()).exit());
        level.beginLeaving();
        call("enterNextRoom");
    }

    private static void standIn(Level level, com.badlogic.gdx.math.Rectangle r) {
        level.player.position.set(r.x + r.width / 2 - Player.BODY_OFFSET_X - Player.BODY_WIDTH / 2f, r.y + r.height / 2 - Player.BODY_OFFSET_Y - Player.BODY_HEIGHT / 2f);
    }

    /** Every room of forest-2 up to the fork, everything taken on the way, the copse's side room included. */
    private void gatherToTheFork() throws Exception {
        while (!"forest-fork".equals(room())) {
            take(ItemType.COIN);
            take(ItemType.BAT);
            if ("forest-copse".equals(room())) copseTrip(level().forestCoinsSecured() >= COPSE_COINS ? 0 : COPSE_COINS);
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
        assertTrue(stock().spend());
        call("enterNextRoom"); // forest-walls
        take(ItemType.BAT); // in the room that is left: provisional
        assertTrue(stock().spend());
        quitAndContinue();
        assertEquals("forest-walls", room());
        assertEquals(0, game.coinsCollected());
        assertEquals(RangedStock.CAPACITY - 1, stock().count(), "the fireballs as the room was entered");
        assertTrue(game.artifacts().items().isEmpty());
        assertEquals(1, collectables(ItemType.BAT).size(), "back in its place");
        take(ItemType.BAT);
        walkTo("forest-copse");
        copseTrip(COPSE_COINS); // carried out of the side room, so secured in the room that is left as well (D205)
        call("enterNextRoom"); // forest-gate
        quitAndContinue();
        quitAndContinue(); // twice in a row changes nothing
        assertTrue(game.artifacts().hasIngredient(ItemType.BAT));
        assertEquals(COPSE_COINS, game.coinsCollected());
        gatherToTheFork();
        assertEquals(COINS_AT_THE_FORK, game.coinsCollected());
        mushroomTrip();
        call("enterNextRoom"); // the healer
        choose(HealerDialogue.Choice.RETURN);
        assertEquals("forest-entry", room());
        quitAndContinue();
        assertEquals("forest-entry", room(), "the collection trip is saved as it begins");
        call("enterNextRoom");
        assertTrue(collectables(ItemType.BAT).isEmpty());
        assertEquals(PRICE, game.coinsCollected());
        walkTo("forest-copse");
        enterDen(COPSE_DEN);
        assertTrue(collectables(ItemType.COIN).isEmpty(), "no coin carried out is there again");
        leaveDen(COPSE_DEN);
        walkTo("forest-canopy");
        assertTrue(collectables(ItemType.COIN).isEmpty(), "nor the canopy's");
        walkTo("forest-fork");
        enterDen(FORK_DEN);
        assertTrue(collectables(ItemType.COIN).isEmpty());
        assertEquals(PRICE, game.coinsCollected());
    }

    /** The side rooms' coins one at a time (#947): each trip secures what it carried out, a death in the den rolls back only that visit's coin, and neither a Continue nor the next visit gives one twice. */
    @Test void theDensCoinsAreTakenOneAtATimeAndNeverTwice() throws Exception {
        startAt(FOREST_2);
        walkTo("forest-copse");
        copseTrip(1);
        assertEquals(1, game.coinsCollected());
        enterDen(COPSE_DEN);
        assertEquals(COPSE_COINS - 1, collectables(ItemType.COIN).size(), "the second visit finds the other two");
        collectables(ItemType.COIN).get(0).collideWithPlayer();
        die();
        assertTrue(level().inSideRoom(), "a death in the den starts the den again (D3)");
        assertEquals(1, game.coinsCollected(), "the second coin is rolled back, the first kept");
        assertEquals(COPSE_COINS - 1, collectables(ItemType.COIN).size());
        collectables(ItemType.COIN).get(0).collideWithPlayer();
        quitAndContinue(); // quitting inside the den: the coin in hand there was not carried out
        assertEquals("forest-copse", room());
        assertEquals(1, game.coinsCollected());
        copseTrip(1);
        quitAndContinue();
        assertEquals(2, game.coinsCollected());
        assertEquals(2, level().forestCoinsSecured());
        enterDen(COPSE_DEN);
        assertEquals(1, collectables(ItemType.COIN).size());
        take(ItemType.COIN);
        leaveDen(COPSE_DEN);
        quitAndContinue();
        assertEquals(COPSE_COINS, game.coinsCollected());
        enterDen(COPSE_DEN);
        assertTrue(collectables(ItemType.COIN).isEmpty());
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
        walkTo("forest-copse");
        copseTrip(COPSE_COINS);
        walkTo("forest-canopy");
        quitAndContinue();
        int held = game.coinsCollected();
        assertEquals(COPSE_COINS, held);
        assertEquals(1, take(ItemType.COIN));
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
        walkTo("forest-walls");
        take(ItemType.BAT);
        walkTo("forest-copse");
        copseTrip(COPSE_COINS);
        quitAndContinue();
        assertEquals(1 + COPSE_COINS, game.coinsCollected());
        call("restartLevel");
        play();
        assertEquals("forest-entry", room());
        assertEquals(1, game.coinsCollected());
        assertTrue(game.artifacts().items().isEmpty());
        assertEquals(0, level().forestCoinsSecured());
        quitAndContinue();
        assertEquals("forest-entry", room());
        assertEquals(1, game.coinsCollected());
        walkTo("forest-copse");
        enterDen(COPSE_DEN);
        assertEquals(COPSE_COINS, collectables(ItemType.COIN).size(), "Restart Level gives the side room's coins back");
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
        enterDen(FORK_DEN);
        take(ItemType.MUSHROOM);
        assertEquals(FORK_DEN_COINS, take(ItemType.COIN));
        quitAndContinue(); // quitting inside the den
        assertEquals("forest-fork", room());
        assertEquals(level().roomLayout.decoyNamed("forest-fork-den").start(), level().player.position, "beside the portal (D205)");
        assertEquals(COINS_AT_THE_FORK, game.coinsCollected(), "with what the fork was entered with");
        assertFalse(game.artifacts().hasIngredient(ItemType.MUSHROOM), "the den's Mushroom was not carried out");
        mushroomTrip();
        quitAndContinue();
        assertEquals("forest-fork", room());
        assertNotEquals(level().roomLayout.decoyNamed("forest-fork-den").start(), level().player.position, "the trip is over: the room's start");
        assertTrue(game.artifacts().hasIngredient(ItemType.MUSHROOM));
        assertEquals(PRICE, game.coinsCollected());
        enterDen(FORK_DEN);
        assertTrue(collectables(ItemType.MUSHROOM).isEmpty(), "and it is not there twice");
        assertTrue(collectables(ItemType.COIN).isEmpty(), "nor are the coins");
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
        walkTo("forest-canopy");
        assertEquals(1, collectables(ItemType.COIN).size(), "Restart Level gives the level back");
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
        assertEquals(COINS_AT_THE_FORK, game.coinsCollected());
        walkTo("forest-fork");
        mushroomTrip();
        assertEquals(PRICE, game.coinsCollected());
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
