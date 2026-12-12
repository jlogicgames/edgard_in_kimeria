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
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Saving in every room and the Forest's purse (D226, D227) on the real game, levels and preferences file: {@link #quitAndContinue} throws
 * the game away and starts a new one on the same file, as closing the window or the tab does.
 */
class KimeriaGameRoomSaveTest {
    private static final int FOREST_1 = 1, FOREST_2 = 2, FOREST_3 = 3, PRICE = 6;
    /** The coins of forest-3 (#947, D243): three in the copse's side room are in hand at the fork, two more lie in the fork's side room; the sixth of the price comes from an earlier level. */
    private static final int COPSE_COINS = 3, FORK_DEN_COINS = 2, COINS_AT_THE_FORK = COPSE_COINS, LEVEL_COINS = COPSE_COINS + FORK_DEN_COINS;
    /** The object id of the lore page in the burrow cave of forest-2 (the map's fourth page). */
    private static final int BURROW_CAVE_PAGE = 6776;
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

    /** The same, with the one coin of an earlier level that the price needs (D230). */
    private void startForestThreeWithACoin() throws Exception {
        progress.save(FOREST_3, 0, 0, RoomSave.levelStart("forest-3", 1, RangedStock.CAPACITY, List.of()));
        call("continueGame");
        play();
        assertEquals(1, game.coinsCollected());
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

    /** Every room of forest-3 up to the fork, everything taken on the way, the copse's side room included. */
    private void gatherToTheFork() throws Exception {
        while (!"forest-fork".equals(room())) {
            take(ItemType.COIN);
            take(ItemType.BAT);
            if ("forest-copse".equals(room())) copseTrip(level().forestCoinsSecured() >= COPSE_COINS ? 0 : COPSE_COINS);
            call("enterNextRoom");
        }
    }

    /** Through the last rooms of forest-3 to the healer, who stands at the exit of the room before the boss. */
    private void toTheHealer() throws Exception {
        walkTo("forest-brow");
        call("enterNextRoom");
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
        startAt(FOREST_3);
        assertTrue(stock().spend());
        walkTo("forest-ridge");
        take(ItemType.BAT); // in the room that is left: provisional
        assertTrue(stock().spend());
        quitAndContinue();
        assertEquals("forest-ridge", room());
        assertEquals(0, game.coinsCollected());
        assertEquals(RangedStock.CAPACITY - 1, stock().count(), "the fireballs as the room was entered");
        assertTrue(game.artifacts().items().isEmpty());
        assertEquals(1, collectables(ItemType.BAT).size(), "back in its place");
        take(ItemType.BAT);
        walkTo("forest-copse");
        copseTrip(COPSE_COINS); // carried out of the side room, so secured in the room that is left as well (D205)
        call("enterNextRoom"); // forest-fork
        quitAndContinue();
        quitAndContinue(); // twice in a row changes nothing
        assertTrue(game.artifacts().hasIngredient(ItemType.BAT));
        assertEquals(COPSE_COINS, game.coinsCollected());
        walkTo("forest-fork");
        assertEquals(COINS_AT_THE_FORK, game.coinsCollected());
        mushroomTrip();
        toTheHealer();
        choose(HealerDialogue.Choice.RETURN);
        assertEquals("forest-nest", room());
        quitAndContinue();
        assertEquals("forest-nest", room(), "the collection trip is saved as it begins");
        walkTo("forest-ridge");
        assertTrue(collectables(ItemType.BAT).isEmpty());
        assertEquals(LEVEL_COINS, game.coinsCollected());
        walkTo("forest-copse");
        enterDen(COPSE_DEN);
        assertTrue(collectables(ItemType.COIN).isEmpty(), "no coin carried out is there again");
        leaveDen(COPSE_DEN);
        walkTo("forest-fork");
        enterDen(FORK_DEN);
        assertTrue(collectables(ItemType.COIN).isEmpty());
        assertEquals(LEVEL_COINS, game.coinsCollected());
    }

    /** The side rooms' coins one at a time (#947): each trip secures what it carried out, a death in the den rolls back only that visit's coin, and neither a Continue nor the next visit gives one twice. */
    @Test void theDensCoinsAreTakenOneAtATimeAndNeverTwice() throws Exception {
        startAt(FOREST_3);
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
        startAt(FOREST_3);
        walkTo("forest-copse");
        Enemy<?> killed = level().objects.stream().filter(Enemy.class::isInstance).map(o -> (Enemy<?>) o)
            .filter(e -> !(e instanceof com.jlogicsoftware.kimeria.entity.enemy.Bat)).findFirst().orElseThrow();
        long before = enemies();
        killed.collidedWithActor(true);
        walkTo("forest-fork");
        quitAndContinue();
        toTheHealer();
        choose(HealerDialogue.Choice.RETURN);
        walkTo("forest-copse");
        assertEquals(before - 1, enemies());
        die();
        assertEquals(before - 1, enemies());
    }

    private long enemies() throws Exception {
        return level().objects.stream().filter(Enemy.class::isInstance).count();
    }

    @Test void aDeathAfterAContinueIsADeathInThatRoom() throws Exception {
        progress.save(FOREST_2, 0, 0, RoomSave.levelStart("forest-2", COPSE_COINS, RangedStock.CAPACITY, List.of())); // coins of an earlier level
        call("continueGame");
        play();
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
        quitAndContinue();
        assertEquals("forest-entry", room());
        assertEquals(1, game.coinsCollected());
        game.loadNextLevel(); // forest-3's start
        assertEquals(1, progress.room().coins(), "the next level's start is saved at once, with the coin");
        quitAndContinue();
        assertEquals("forest-nest", room());
        assertEquals(1, game.coinsCollected());
        walkTo("forest-ridge");
        take(ItemType.BAT);
        walkTo("forest-copse");
        copseTrip(COPSE_COINS);
        quitAndContinue();
        assertEquals(1 + COPSE_COINS, game.coinsCollected());
        call("restartLevel");
        play();
        assertEquals("forest-nest", room());
        assertEquals(1, game.coinsCollected());
        assertTrue(game.artifacts().items().isEmpty());
        assertEquals(0, level().forestCoinsSecured());
        quitAndContinue();
        assertEquals("forest-nest", room());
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
        startAt(FOREST_3);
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
        assertEquals(LEVEL_COINS, game.coinsCollected());
        enterDen(FORK_DEN);
        assertTrue(collectables(ItemType.MUSHROOM).isEmpty(), "and it is not there twice");
        assertTrue(collectables(ItemType.COIN).isEmpty(), "nor are the coins");
    }

    @Test void thePaymentIsNeitherLostNorRepeatedByReloading() throws Exception {
        startForestThreeWithACoin();
        gatherToTheFork();
        mushroomTrip();
        toTheHealer();
        choose(HealerDialogue.Choice.BREW);
        assertEquals(0, game.coinsCollected());
        quitAndContinue(); // closed between the payment and the fight: the payment has not happened
        assertEquals("forest-brow", room());
        assertEquals(PRICE, game.coinsCollected());
        assertFalse(game.artifacts().bossElixirActive("forest-3"));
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
            assertTrue(game.artifacts().bossElixirActive("forest-3"));
            assertFalse(level().healerAhead());
            die();
            assertTrue(game.artifacts().bossElixirActive("forest-3"));
        }
        call("restartLevel");
        play();
        assertEquals(1, game.coinsCollected());
        assertFalse(game.artifacts().bossElixirActive("forest-3"));
        walkTo("forest-copse");
        enterDen(COPSE_DEN);
        assertEquals(COPSE_COINS, collectables(ItemType.COIN).size(), "Restart Level gives the level back");
    }

    @Test void theBossWithoutTheElixirCanStillSendHimBackAfterAContinue() throws Exception {
        startForestThreeWithACoin();
        gatherToTheFork();
        toTheHealer();
        choose(HealerDialogue.Choice.FIGHT);
        call("enterNextRoom");
        quitAndContinue();
        for (int i = 0; i < 10; i++) level().playerDied();
        assertTrue(level().takeBossRetryOffer(), "deaths in the fight count (D183)");
        set("healer", HealerDialogue.bossRetry(true));
        choose(HealerDialogue.Choice.GATHER);
        quitAndContinue();
        assertEquals("forest-nest", room());
        assertEquals(1 + COINS_AT_THE_FORK, game.coinsCollected());
        walkTo("forest-fork");
        mushroomTrip();
        assertEquals(PRICE, game.coinsCollected());
        walkTo("forest-brow");
        assertTrue(level().healerAhead());
        call("enterNextRoom");
        assertTrue(level().canBrew());
    }

    @Test void theHealerRemembersTheFirstMeetingAfterAContinue() throws Exception {
        startAt(FOREST_3);
        toTheHealer();
        choose(HealerDialogue.Choice.RETURN);
        quitAndContinue();
        walkTo("forest-brow");
        assertTrue(level().beginPreBossHealerMeeting());
    }

    @Test void coinsOfTheWholeForestPayAndTheSurplusStays() throws Exception {
        startAt(FOREST_1);
        walkTo("forest-1-tree");
        take(ItemType.COIN);
        game.loadNextLevel();
        call("loadLevel");
        assertEquals("forest-2", level().name);
        walkTo("forest-canopy");
        assertEquals(1, take(ItemType.COIN));
        call("enterNextRoom");
        game.loadNextLevel();
        call("loadLevel");
        assertEquals("forest-3", level().name);
        gatherToTheFork();
        mushroomTrip();
        assertEquals(PRICE + 1, game.coinsCollected());
        toTheHealer();
        assertTrue(level().canBrew());
        choose(HealerDialogue.Choice.BREW);
        assertEquals(1, game.coinsCollected());
    }

    /** Coins cross every level of the run, which is right only while every level is the Forest: a second stage must decide what the first one's coins buy. */
    @Test void everyLevelIsTheForestAndTheForestHoldsTwoCoinsMoreThanThePrice() throws Exception {
        for (String name : KimeriaGame.levelNames()) assertTrue(name.startsWith("forest-"), name);
        int total = 0;
        for (int index : new int[]{FOREST_1, FOREST_2, FOREST_3}) {
            startAt(index);
            total += level().forestCoinTotal();
            if (index == FOREST_3) {
                assertEquals(PRICE, level().coinPrice());
                assertEquals(LEVEL_COINS, level().forestCoinTotal(), "the healer's return works only within his level, so one coin has to be brought (D230, D243)");
            }
            prefs.clear(); prefs.flush(); boot();
        }
        assertEquals(PRICE + 2, total, "two coins may be skipped: the Forest holds eight, the verge den's the eighth (#960, D230)");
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
        game.loadNextLevel();
        set("coinsCollected", 1);
        call("loadLevel");
        gatherToTheFork();
        mushroomTrip();
        toTheHealer();
        choose(HealerDialogue.Choice.BREW);
        assertEquals(List.of(ItemType.MUSHROOM), game.artifacts().items().stream().map(ArtifactInventory.Pickup::type).toList(), "one of each is paid");
        choose(HealerDialogue.Choice.FIGHT);
        call("enterNextRoom");
        quitAndContinue();
        assertEquals(1, game.artifacts().items().size());
        assertTrue(game.artifacts().bossElixirActive("forest-3"));
        call("restartLevel");
        quitAndContinue(); // closed while the level loads: the restart holds
        assertEquals("forest-nest", room());
        assertTrue(game.artifacts().hasIngredient(ItemType.MUSHROOM));
        assertFalse(game.artifacts().bossElixirActive("forest-3"));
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

    // ---- D243: a save written before forest-2 was split ----

    /** A save as the build before the split wrote it: level index 2, the room in forest-2. */
    private void oldSave(String room, int coins, boolean elixir, Set<Integer> taken, Set<Integer> defeated, List<ArtifactInventory.Pickup> pickups) {
        progress.save(FOREST_2, 0, 0, new RoomSave("forest-2", room, 1, coins, 2, 1, true, elixir, taken, defeated, pickups));
        assertEquals(FOREST_2, prefs.getInteger(Settings.KEY_NEXT_LEVEL));
    }

    private static final ArtifactInventory.Pickup OLD_BAT = new ArtifactInventory.Pickup("forest-2", 94, ItemType.BAT),
        OLD_MUSHROOM = new ArtifactInventory.Pickup("forest-2", 95, ItemType.MUSHROOM), OLD_PAGE = new ArtifactInventory.Pickup("forest-2", 1767, ItemType.PAGE, 4);

    @Test void anOldSaveInAMovedRoomContinuesInForestThreeInThatRoomWithWhatItHeld() throws Exception {
        for (String room : List.of("forest-glade", "forest-ridge", "forest-copse", "forest-fork", "forest-boss")) {
            oldSave(room, 5, false, Set.of(39, 87, 96), Set.of(193), List.of(OLD_BAT, OLD_PAGE));
            for (int i = 0; i < 2; i++) { // the second time from the save that Continue itself wrote
                quitAndContinue();
                assertEquals(FOREST_3, get("currentLevelIndex"), room);
                assertEquals("forest-3", level().name);
                assertEquals(room, room());
                assertEquals(FOREST_3, prefs.getInteger(Settings.KEY_NEXT_LEVEL), "written anew as a forest-3 save");
                assertEquals(5, game.coinsCollected());
                assertEquals(1, stock().count());
                assertTrue(level().healerMet());
                assertTrue(game.artifacts().hasIngredient(ItemType.BAT));
                assertEquals(1 << 3, game.artifacts().pagesMask(), "the page of forest-2");
                assertTrue(collectables(ItemType.BAT).isEmpty(), "the Bat is not there a second time");
                assertEquals(2, level().forestCoinsSecured(), "two of the copse den's three");
            }
            call("restartLevel");
            play();
            assertEquals("forest-nest", room());
            assertEquals(3, game.coinsCollected(), "the level's start holds all but the two coins that lie in forest-3 again");
            assertEquals(2, stock().count());
            assertTrue(game.artifacts().items().isEmpty(), "and the Bat is over its ledge again");
            assertEquals(1 << 3, game.artifacts().pagesMask());
            prefs.clear(); prefs.flush(); boot();
        }
    }

    @Test void anOldSaveInTheForkKeepsTheWholeElixirInReach() throws Exception {
        oldSave("forest-fork", PRICE, false, Set.of(37, 39, 57, 63, 87, 96), Set.of(), List.of(OLD_BAT, OLD_MUSHROOM));
        quitAndContinue();
        enterDen(FORK_DEN);
        assertTrue(collectables(ItemType.MUSHROOM).isEmpty() && collectables(ItemType.COIN).isEmpty(), "nothing is there twice");
        leaveDen(FORK_DEN);
        toTheHealer();
        assertTrue(level().canBrew());
        choose(HealerDialogue.Choice.BREW);
        assertEquals(0, game.coinsCollected());
        assertTrue(game.artifacts().bossElixirActive("forest-3"));
    }

    @Test void anOldSaveInTheBossRoomKeepsThePaidElixir() throws Exception {
        oldSave("forest-boss", 1, true, Set.of(37, 39, 57, 63, 87, 96), Set.of(), List.of(OLD_BAT, OLD_MUSHROOM));
        quitAndContinue();
        assertEquals("forest-boss", room());
        assertNotNull(level().boss());
        assertTrue(game.artifacts().bossElixirActive("forest-3"));
        assertFalse(level().healerAhead());
        assertTrue(game.artifacts().items().isEmpty());
        call("restartLevel");
        play();
        assertEquals(2, game.coinsCollected(), "the seven coins of the run but the five that lie in forest-3 again");
    }

    @Test void anOldSideTripMarkOfAMovedDenContinuesBesideItsPortal() throws Exception {
        for (String den : List.of(COPSE_DEN, FORK_DEN)) for (boolean withRoom : new boolean[]{true, false}) {
            String room = den.equals(COPSE_DEN) ? "forest-copse" : "forest-fork";
            if (withRoom) oldSave(room, 2, false, Set.of(), Set.of(), List.of());
            else progress.save(FOREST_2); // before D226 a save held no room
            progress.setSideTrip(FOREST_2, den);
            quitAndContinue();
            assertEquals("forest-3", level().name);
            assertEquals(room, room());
            assertEquals(level().roomLayout.decoyNamed(den).start(), level().player.position);
            assertEquals(withRoom ? 2 : 0, game.coinsCollected());
            assertFalse(prefs.contains(Settings.KEY_SIDE_TRIP));
            prefs.clear(); prefs.flush(); boot();
        }
    }

    @Test void anOldSaveInARoomThatStayedContinuesThereAndItsBatIsTheOneOfForestThree() throws Exception {
        for (String room : List.of("forest-entry", "forest-walls", "forest-fissure", "forest-roost", "forest-hollow", "forest-canopy", "forest-gate")) {
            oldSave(room, 4, false, Set.of(39), Set.of(), List.of(OLD_BAT));
            quitAndContinue();
            assertEquals(FOREST_2, get("currentLevelIndex"));
            assertEquals(room, room());
            assertEquals(4, game.coinsCollected());
            assertTrue(game.artifacts().hasIngredient(ItemType.BAT));
            call("restartLevel");
            play();
            assertEquals("forest-entry", room());
            assertEquals(1, game.coinsCollected());
            assertTrue(game.artifacts().hasIngredient(ItemType.BAT), "this level has no Bat to find again, so it stays");
            game.loadNextLevel();
            play();
            walkTo("forest-ridge");
            assertTrue(collectables(ItemType.BAT).isEmpty(), room + ": the Bat is not there a second time");
            assertTrue(game.artifacts().hasIngredient(ItemType.BAT));
            prefs.clear(); prefs.flush(); boot();
        }
    }

    /** The last room of forest-2 (#952) leads to forest-3, whose first room is the next one saved. */
    @Test void theVergeLeadsToForestThree() throws Exception {
        startAt(FOREST_2);
        walkTo("forest-verge");
        assertFalse(level().hasNextRoom());
        game.loadNextLevel();
        assertEquals(FOREST_3, progress.nextLevelIndex());
        quitAndContinue();
        assertEquals("forest-nest", room());
    }

    /** A won game clears its save after the ending; until then the last save is the boss's room, an old one's too. */
    @Test void anOldSaveOfAWonFightWhoseEndingWasNotReachedContinuesAtTheBoss() throws Exception {
        oldSave("forest-boss", 0, false, Set.of(), Set.of(), List.of());
        quitAndContinue();
        level().bossDefeated(); // CampaignFlowTest: the ending itself keeps the save until it has faded
        quitAndContinue();
        assertEquals("forest-boss", room());
        assertNotNull(level().boss());
    }

    // -- the level-end count of finds (D274, #980) --

    /** Everything in the room the hero is in: its coins and pages, then its side room's if it has one (D205); the pickups stay provisional until the room is left. */
    private void takeEverythingHere() throws Exception {
        take(ItemType.COIN);
        take(ItemType.PAGE);
        var decoy = level().roomLayout.decoyIn(level().currentRoomNumber() - 1);
        if (decoy == null) return;
        enterDen(decoy.side());
        take(ItemType.COIN);
        take(ItemType.PAGE);
        leaveDen(decoy.side());
    }

    /** Takes everything in each room from here through {@code room}, secures it by leaving that room, and stands in the next. */
    private void gatherThrough(String room) throws Exception {
        for (boolean last = false; !last; ) { last = room.equals(room()); takeEverythingHere(); call("enterNextRoom"); }
    }

    /** The salute of the last room, started as the checkpoint starts it, and the counts it took. */
    private com.jlogicsoftware.kimeria.world.LevelFinds salute() throws Exception {
        Player hero = level().player;
        hero.debugTriggerCheckpoint();
        assertTrue(hero.saluteElapsed() >= 0f);
        return hero.saluteFinds();
    }

    @Test void theLevelEndCountOfForestOneSurvivesAContinueAndIsTakenAtTheSalute() throws Exception {
        startAt(FOREST_1);
        set("gameStarted", true);
        gatherThrough("forest-1-hive");
        int found = level().finds().pagesFound();
        assertTrue(found >= 1, "the hive's page at the least");
        quitAndContinue();
        assertEquals(found, level().finds().pagesFound(), "a Continue brings this level's pages back per level, from the room save");
        assertEquals(3, level().finds().pagesTotal());
        while (level().hasNextRoom()) { takeEverythingHere(); call("enterNextRoom"); }
        takeEverythingHere();
        assertEquals(new com.jlogicsoftware.kimeria.world.LevelFinds(3, 3, 1, 1), salute(), "the page found before the Continue is counted once, with the others");
    }

    @Test void aCoinSpentAtTheHealerStillCountsAsFound() throws Exception {
        startForestThreeWithACoin();
        gatherToTheFork();
        mushroomTrip();
        toTheHealer();
        assertEquals(LEVEL_COINS, level().finds().coinsFound());
        choose(HealerDialogue.Choice.BREW);
        assertEquals(0, game.coinsCollected(), "the purse is empty");
        assertEquals(LEVEL_COINS, level().finds().coinsFound(), "the pickups found are not the purse");
        assertEquals(LEVEL_COINS, level().finds().coinsTotal());
    }

    @Test void theLevelEndCountOfForestTwoIncludesItsCavesAcrossAContinue() throws Exception {
        startAt(FOREST_2);
        set("gameStarted", true);
        while (!"forest-burrow".equals(room())) { takeEverythingHere(); call("enterNextRoom"); }
        takeEverythingHere(); // the burrow cave's page
        int pages = level().finds().pagesFound();
        assertTrue(pages >= 1, "the cave's page is secured on the way out");
        quitAndContinue();
        assertEquals(pages, level().finds().pagesFound(), "the cave's page survives the Continue");
        assertTrue(game.artifacts().contains("forest-2", BURROW_CAVE_PAGE), "and it is the burrow cave's page that is held");
        while (level().hasNextRoom()) { takeEverythingHere(); call("enterNextRoom"); }
        takeEverythingHere();
        assertEquals(new com.jlogicsoftware.kimeria.world.LevelFinds(4, 4, 2, 2), salute());
    }
}
