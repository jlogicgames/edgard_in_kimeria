package com.jlogicsoftware.kimeria;

import com.badlogic.gdx.backends.headless.HeadlessPreferences;
import com.badlogic.gdx.files.FileHandle;
import com.jlogicsoftware.kimeria.testsupport.MetricsFont;
import com.jlogicsoftware.kimeria.ui.FontSizes;
import com.jlogicsoftware.kimeria.ui.Overlay;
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
    private static final int FOREST_1 = 1, FOREST_2 = 2, FOREST_3 = 3, FOREST_4 = 4, PRICE = 6, FIREBALL_PRICE = 5;
    /**
     * The coins of the Forest (D305, one coin a cave): forest-1 holds three (the tree's room and its two caves), forest-2 three (the canopy and two dens), forest-3 two (one in the
     * copse's side room, in hand at the fork, and one in the fork's); forest-4, which sells the elixir, holds three in its own caves (D283). Eleven in all, the price six, so the
     * earlier levels hold eight and forest-3 alone can no longer make up three missing coins.
     */
    private static final int COPSE_COINS = 1, FORK_DEN_COINS = 1, COINS_AT_THE_FORK = COPSE_COINS, LEVEL_COINS = COPSE_COINS + FORK_DEN_COINS;
    /** The coins held on arrival in a test that stands for the earlier levels' purse (an arbitrary amount, kept at the three the tests were written with). */
    private static final int EARLIER_PURSE = 3;
    private static final List<String> FOREST_4_DENS = List.of("forest-noose-den", "forest-logs-den", "forest-scar-den");
    /** The object id of the lore page in the burrow cave of forest-2 (the map's second page, the third of the Forest). */
    private static final int BURROW_CAVE_PAGE = 6776;
    private static final String COPSE_DEN = "forest-copse-den", FORK_DEN = "forest-fork-den", NOOSE_DEN = "forest-noose-den";

    @TempDir Path directory;
    private final HeadlessLevelHarness harness = new HeadlessLevelHarness();
    private KimeriaGame game;
    private SavedProgress progress;
    private HeadlessPreferences prefs;

    private void set(String name, Object value) throws Exception { Field f = KimeriaGame.class.getDeclaredField(name); f.setAccessible(true); f.set(game, value); }
    private Object get(String name) throws Exception { Field f = KimeriaGame.class.getDeclaredField(name); f.setAccessible(true); return f.get(game); }
    private void call(String name) throws Exception {
        Method m = KimeriaGame.class.getDeclaredMethod(name); m.setAccessible(true); m.invoke(game);
        // forest-teeth opens the healer's word of the wolf dens once (#995); a walk through it hears it out, as a player does
        if (name.equals("enterNextRoom") && get("healer") instanceof HealerDialogue d && d.kind() == HealerDialogue.Kind.TALE_DEN) choose(HealerDialogue.Choice.CONTINUE);
    }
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
        set("overlay", new Overlay(harness.assets(), 640, 360, null)); // the map after an exit cuts its names with it
        call("buildMenus");
    }

    @BeforeEach void setUp() throws Exception {
        harness.setUp();
        harness.font = new MetricsFont(FontSizes.BODY);
        boot();
        // The later seams' spreads are read already (D293): these tests walk the exits to check room saves, not the story (CampaignFlowTest).
        progress.setChapterTold(ChapterSeam.WOLVES, true);
        progress.setChapterTold(ChapterSeam.OWLS, true);
    }
    @AfterEach void restore() { harness.restoreGlobals(); }

    /** The exit of the level: the map that follows (D318) is left at once, as a press leaves it. */
    private void finishLevel() throws Exception {
        game.loadNextLevel();
        if ("MAP".equals(String.valueOf(get("uiState")))) call("closeMap");
    }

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

    /** A run at the start of forest-4, the healer's level, holding {@code coins} of the earlier levels (its caves hold three more, D283). */
    private void startForestFourWithCoins(int coins) throws Exception {
        progress.save(FOREST_4, 0, 0, RoomSave.levelStart("forest-4", coins, RangedStock.CAPACITY, List.of()));
        call("continueGame");
        play();
        assertEquals(coins, game.coinsCollected());
        assertEquals("forest-4", level().name);
    }

    private void walkOn() throws Exception { call("enterNextRoom"); }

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

    /** Through forest-fork's portal to its side room, taking the two coins, and back (D205). */
    private void forkTrip() throws Exception {
        enterDen(FORK_DEN);
        assertEquals(FORK_DEN_COINS, take(ItemType.COIN));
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

    /** Every room of forest-3 up to the fork, every coin taken on the way, the copse's side room included. */
    private void gatherToTheFork() throws Exception {
        while (!"forest-fork".equals(room())) {
            take(ItemType.COIN);
            if ("forest-copse".equals(room())) copseTrip(level().forestCoinsSecured() >= COPSE_COINS ? 0 : COPSE_COINS);
            call("enterNextRoom");
        }
    }

    /** Every room of forest-4 up to the one before the boss, the Mushroom and the Bat taken where they lie. */
    private void gatherToTheHealer() throws Exception {
        for (;;) {
            take(ItemType.MUSHROOM);
            take(ItemType.BAT);
            if (level().healerAhead()) return;
            call("enterNextRoom");
        }
    }

    /** Through the last rooms of forest-4 to the healer, who stands at the exit of the room before the boss. */
    private void toTheHealer() throws Exception {
        while (!level().healerAhead()) call("enterNextRoom");
        call("enterNextRoom");
    }

    /** The room before the boss, where the healer stands: the last room that is not the boss's. */
    private void walkToTheHealersRoom() throws Exception {
        while (!level().healerAhead()) call("enterNextRoom");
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

    private void startNewGame() throws Exception {
        Method start = KimeriaGame.class.getDeclaredMethod("startGame", Class.forName("com.jlogicsoftware.kimeria.KimeriaGame$StartData"));
        start.setAccessible(true);
        var data = Class.forName("com.jlogicsoftware.kimeria.KimeriaGame$StartData").getDeclaredConstructors()[0];
        data.setAccessible(true);
        start.invoke(game, data.newInstance(0, 0, true));
        play();
    }

    /** One fireball of three (D339): a Continue, a death and Restart Level bring back that one, and what is found on the road adds to it. */
    @Test void aNewGameStartsWithOneFireballAndKeepsWhatItFinds() throws Exception {
        startAt(FOREST_4); // the run played before it held a full stock
        assertEquals(RangedStock.CAPACITY, stock().count());
        startNewGame();
        assertEquals(1, stock().count());
        assertEquals(3, stock().capacity());
        assertEquals(1, progress.room().ammo());
        assertEquals(1, progress.room().levelAmmo());
        quitAndContinue();
        assertEquals(1, stock().count());
        assertTrue(stock().spend());
        die();
        assertEquals(1, stock().count(), "a death gives the spent one back");
        assertTrue(stock().spend());
        call("restartLevel");
        play();
        assertEquals(1, stock().count(), "Restart Level too");
        while (level().hasNextRoom()) walkOn();
        set("tutorialOutroShown", true); // the farewell is read
        finishLevel();
        play();
        assertEquals("forest-1-mob", room());
        assertEquals(1, stock().count(), "the tutorial holds no refill");
        level().objects.stream().filter(com.jlogicsoftware.kimeria.entity.items.FireballRefill.class::isInstance)
            .map(com.jlogicsoftware.kimeria.entity.items.FireballRefill.class::cast).findFirst().orElseThrow().collideWithPlayer();
        assertEquals(2, stock().count());
        walkOn();
        quitAndContinue();
        assertEquals(2, stock().count(), "secured by the next room");
        call("restartLevel");
        play();
        assertEquals(1, stock().count(), "the level began with one");
    }

    /** A save written while a new game began with three (before D339) keeps what it held, in the tutorial too. */
    @Test void aSaveFromBeforeTheSingleFireballKeepsItsThree() throws Exception {
        progress.save(0, 0, 0, RoomSave.levelStart("forest-0", 0, 3, List.of()));
        quitAndContinue();
        assertEquals(3, stock().count());
        walkOn();
        quitAndContinue();
        assertEquals(3, stock().count());
        call("restartLevel");
        play();
        assertEquals(3, stock().count(), "its level began with three");
    }

    @Test void aNewGameIsSavedInItsFirstRoomAndTellsTheFairyPieceAgain() throws Exception {
        startNewGame();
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
        startAt(FOREST_4);
        assertTrue(stock().spend());
        walkTo("forest-roots");
        take(ItemType.MUSHROOM); // in the room that is left: provisional
        assertTrue(stock().spend());
        quitAndContinue();
        assertEquals("forest-roots", room());
        assertEquals(0, game.coinsCollected());
        assertEquals(RangedStock.CAPACITY - 1, stock().count(), "the fireballs as the room was entered");
        assertTrue(game.artifacts().items().isEmpty());
        assertEquals(1, collectables(ItemType.MUSHROOM).size(), "back in its place");
        take(ItemType.MUSHROOM);
        walkTo("forest-gorge"); // leaving the roots secures it
        quitAndContinue();
        quitAndContinue(); // twice in a row changes nothing
        assertEquals("forest-gorge", room());
        assertTrue(game.artifacts().hasIngredient(ItemType.MUSHROOM));
        assertEquals(1, collectables(ItemType.BAT).size());
        take(ItemType.BAT);
        toTheHealer();
        choose(HealerDialogue.Choice.RETURN);
        assertEquals("forest-hush", room(), "no coin is held, so the way back (#959) reaches the first room");
        quitAndContinue();
        assertEquals("forest-hush", room(), "the collection trip is saved as it begins");
        walkTo("forest-roots");
        assertTrue(collectables(ItemType.MUSHROOM).isEmpty());
        walkTo("forest-gorge");
        assertTrue(collectables(ItemType.BAT).isEmpty());
        assertTrue(game.artifacts().hasIngredient(ItemType.MUSHROOM) && game.artifacts().hasIngredient(ItemType.BAT));
    }

    /**
     * The side rooms' coins one at a time (#947): each trip secures what it carried out, a death in the den rolls back only that visit's coin, and neither a Continue nor the next
     * visit gives one twice. With one coin a cave (D305) the "one at a time" is the copse's coin and then the fork's, in two trips.
     */
    @Test void theDensCoinsAreTakenOneAtATimeAndNeverTwice() throws Exception {
        startAt(FOREST_3);
        walkTo("forest-copse");
        enterDen(COPSE_DEN);
        assertEquals(COPSE_COINS, collectables(ItemType.COIN).size(), "the den holds its coin");
        collectables(ItemType.COIN).get(0).collideWithPlayer();
        die();
        assertTrue(level().inSideRoom(), "a death in the den starts the den again (D3)");
        assertEquals(0, game.coinsCollected(), "the coin of a visit that ended in a death is rolled back");
        assertEquals(COPSE_COINS, collectables(ItemType.COIN).size(), "and lies where it did");
        collectables(ItemType.COIN).get(0).collideWithPlayer();
        quitAndContinue(); // quitting inside the den: the coin in hand there was not carried out
        assertEquals("forest-copse", room());
        assertEquals(0, game.coinsCollected());
        copseTrip(COPSE_COINS);
        quitAndContinue();
        assertEquals(COPSE_COINS, game.coinsCollected());
        assertEquals(COPSE_COINS, level().forestCoinsSecured());
        enterDen(COPSE_DEN);
        assertTrue(collectables(ItemType.COIN).isEmpty(), "carried out and secured: not there a second time");
        leaveDen(COPSE_DEN);
        walkTo("forest-fork"); // the second trip adds its own coin to the first
        enterDen(FORK_DEN);
        assertEquals(FORK_DEN_COINS, take(ItemType.COIN));
        die();
        assertTrue(level().inSideRoom(), "a death in the fork's den starts the den again");
        assertEquals(COPSE_COINS, game.coinsCollected(), "the fork's coin is rolled back, the copse's kept");
        assertEquals(COPSE_COINS, level().forestCoinsSecured(), "the first trip's coin stays secured");
        assertEquals(FORK_DEN_COINS, collectables(ItemType.COIN).size(), "the fork's coin lies where it did");
        take(ItemType.COIN);
        leaveDen(FORK_DEN);
        assertEquals("forest-fork", room());
        quitAndContinue();
        assertEquals(LEVEL_COINS, game.coinsCollected());
        assertEquals(LEVEL_COINS, level().forestCoinsSecured());
        enterDen(FORK_DEN);
        assertTrue(collectables(ItemType.COIN).isEmpty());
    }

    @Test void killedMonstersOfTheRoomsBehindStayDeadAndTheLoadedRoomsOwnAreAlive() throws Exception {
        startAt(FOREST_4);
        walkTo("forest-eaves");
        Enemy<?> killed = level().objects.stream().filter(Enemy.class::isInstance).map(o -> (Enemy<?>) o)
            .filter(e -> !(e instanceof com.jlogicsoftware.kimeria.entity.enemy.Bat)).findFirst().orElseThrow();
        long before = enemies();
        killed.collidedWithActor(true);
        walkTo("forest-noose");
        quitAndContinue();
        toTheHealer();
        choose(HealerDialogue.Choice.RETURN);
        walkTo("forest-eaves");
        assertEquals(before - 1, enemies());
        die();
        assertEquals(before - 1, enemies());
    }

    private long enemies() throws Exception {
        return level().objects.stream().filter(Enemy.class::isInstance).count();
    }

    @Test void aDeathAfterAContinueIsADeathInThatRoom() throws Exception {
        progress.save(FOREST_2, 0, 0, RoomSave.levelStart("forest-2", EARLIER_PURSE, RangedStock.CAPACITY, List.of())); // coins of an earlier level
        call("continueGame");
        play();
        walkTo("forest-canopy");
        quitAndContinue();
        int held = game.coinsCollected();
        assertEquals(EARLIER_PURSE, held);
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
        finishLevel(); // forest-2's start
        quitAndContinue();
        assertEquals("forest-entry", room());
        assertEquals(1, game.coinsCollected());
        finishLevel(); // forest-3's start
        assertEquals(1, progress.room().coins(), "the next level's start is saved at once, with the coin");
        quitAndContinue();
        assertEquals("forest-nest", room());
        assertEquals(1, game.coinsCollected());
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
        walkTo("forest-1-deadfall");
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
        walkTo("forest-1-deadfall");
        assertEquals(1, collectables(ItemType.PAGE).size());
    }

    @Test void theDenAndTheSideTripKeepWorking() throws Exception {
        startAt(FOREST_3);
        gatherToTheFork();
        enterDen(FORK_DEN);
        assertEquals(FORK_DEN_COINS, take(ItemType.COIN));
        quitAndContinue(); // quitting inside the den
        assertEquals("forest-fork", room());
        assertEquals(level().roomLayout.decoyNamed("forest-fork-den").start(), level().player.position, "beside the portal (D205)");
        assertEquals(COINS_AT_THE_FORK, game.coinsCollected(), "with what the fork was entered with");
        forkTrip();
        quitAndContinue();
        assertEquals("forest-fork", room());
        assertNotEquals(level().roomLayout.decoyNamed("forest-fork-den").start(), level().player.position, "the trip is over: the room's start");
        assertEquals(LEVEL_COINS, game.coinsCollected());
        enterDen(FORK_DEN);
        assertTrue(collectables(ItemType.COIN).isEmpty(), "the coins are not there twice");
    }

    /** The web build left the mark of a cave behind (#977): it counts only beside the save of the room the cave is entered from. */
    @Test void aCavesMarkLeftBehindNeverThrowsTheHeroBack() throws Exception {
        startAt(FOREST_3);
        walkTo("forest-fork");
        walkOn();
        String reached = room();
        int coins = game.coinsCollected();
        progress.setSideTrip(FOREST_3, FORK_DEN); // the mark of a cave he left a room ago
        quitAndContinue();
        assertEquals(reached, room(), "the newer save, not the room of the cave's portal");
        assertEquals(coins, game.coinsCollected());
        assertEquals("", progress.sideTrip(), "and the mark is gone");
        quitAndContinue();
        assertEquals(reached, room());
    }

    /** The game never writes a level without its room, so a mark beside no readable room is a leftover (#977). */
    @Test void aCavesMarkWithoutARoomSaveStartsTheLevel() throws Exception {
        startAt(FOREST_3);
        String first = room();
        for (boolean malformed : new boolean[] {false, true}) {
            progress.setSideTrip(FOREST_3, FORK_DEN);
            if (malformed) prefs.putString(Settings.KEY_ROOM_SAVE, "no room save"); else prefs.remove(Settings.KEY_ROOM_SAVE);
            prefs.flush();
            quitAndContinue();
            assertEquals(first, room(), "the level's start, not the portal of a cave further on");
        }
    }

    @Test void thePaymentIsNeitherLostNorRepeatedByReloading() throws Exception {
        startForestFourWithCoins(PRICE);
        gatherToTheHealer();
        String healersRoom = room();
        toTheHealer();
        choose(HealerDialogue.Choice.BREW);
        assertEquals(0, game.coinsCollected());
        quitAndContinue(); // closed between the payment and the fight: the payment has not happened
        assertEquals(healersRoom, room());
        assertEquals(PRICE, game.coinsCollected());
        assertFalse(game.artifacts().bossElixirActive("forest-4"));
        assertTrue(game.artifacts().hasIngredient(ItemType.MUSHROOM), "the roots were left: secured");
        assertTrue(game.artifacts().hasIngredient(ItemType.BAT), "the gorge was left too: secured, nothing in the healer's room to take again");
        call("enterNextRoom");
        choose(HealerDialogue.Choice.BREW);
        choose(HealerDialogue.Choice.FIGHT);
        call("enterNextRoom");
        for (int i = 0; i < 2; i++) { // the fight begun: paid for good, and the elixir is his
            quitAndContinue();
            assertEquals("forest-boss", room());
            assertEquals(0, game.coinsCollected());
            assertTrue(game.artifacts().items().isEmpty());
            assertTrue(game.artifacts().bossElixirActive("forest-4"));
            assertFalse(level().healerAhead());
            die();
            assertTrue(game.artifacts().bossElixirActive("forest-4"));
        }
        call("restartLevel");
        play();
        assertEquals(PRICE, game.coinsCollected());
        assertFalse(game.artifacts().bossElixirActive("forest-4"));
        walkTo("forest-roots");
        assertEquals(1, collectables(ItemType.MUSHROOM).size(), "Restart Level gives the level back");
    }

    /** D304: five coins and no ingredient buy the fireballs alone; the purchase is kept as the elixir is, and the fourth fireball goes with the boss. */
    @Test void theHealersFireballsAreKeptAsTheElixirIsAndEndWithTheBoss() throws Exception {
        startForestFourWithCoins(FIREBALL_PRICE);
        toTheHealer();
        assertFalse(level().canBrew(), "no ingredient");
        choose(HealerDialogue.Choice.FIREBALLS);
        assertEquals(0, game.coinsCollected());
        assertEquals(4, stock().count());
        assertEquals(4, stock().capacity());
        HealerDialogue again = (HealerDialogue) get("healer");
        assertFalse(again.paid(), "the meeting goes on, unpaid");
        assertFalse(again.fireballsOffered(), "bought once");
        quitAndContinue(); // closed between the payment and the fight: the payment has not happened, as with the elixir
        assertEquals(FIREBALL_PRICE, game.coinsCollected());
        assertEquals(3, stock().capacity());
        assertEquals(3, stock().count());
        call("enterNextRoom");
        choose(HealerDialogue.Choice.FIREBALLS);
        choose(HealerDialogue.Choice.FIGHT);
        call("enterNextRoom");
        for (int i = 0; i < 2; i++) { // the fight begun: paid for good
            quitAndContinue();
            assertEquals("forest-boss", room());
            assertEquals(0, game.coinsCollected());
            assertEquals(4, stock().capacity());
            assertEquals(4, stock().count());
            assertFalse(level().canBuyFireballs(), "no second purchase in the fight");
            stock().spend();
            stock().spend();
            die();
            assertEquals(4, stock().count(), "a retry of the boss gives the four charges again");
            assertEquals(4, stock().capacity());
        }
        level().bossDefeated();
        assertEquals(3, stock().capacity());
        assertEquals(3, stock().count(), "the fourth fireball ends with the boss");
        call("restartLevel");
        play();
        assertEquals(FIREBALL_PRICE, game.coinsCollected(), "Restart Level gives the coins back, and with them the purchase");
        assertEquals(3, stock().capacity());
        assertEquals(3, stock().count());
    }

    /** D304: eleven coins buy both, in the order of the hero's choosing; each leaves the other alone, and both are his in the fight. */
    @Test void theElixirAndTheFireballsAreBothBoughtWithTheForestsElevenCoins() throws Exception {
        startForestFourWithCoins(PRICE + FIREBALL_PRICE);
        gatherToTheHealer();
        toTheHealer();
        assertTrue(level().canBrew());
        assertTrue(level().canBuyFireballs());
        choose(HealerDialogue.Choice.BREW);
        HealerDialogue paid = (HealerDialogue) get("healer");
        assertTrue(paid.paid());
        assertTrue(paid.fireballsOffered(), "five coins are left");
        assertEquals(FIREBALL_PRICE, game.coinsCollected());
        choose(HealerDialogue.Choice.FIREBALLS);
        assertSame(paid, get("healer"), "the paid scene stays: the hand-over does not play again");
        assertFalse(paid.fireballsOffered());
        assertEquals(0, game.coinsCollected());
        assertEquals(4, stock().count());
        choose(HealerDialogue.Choice.FIREBALLS); // a second purchase does nothing
        assertEquals(0, game.coinsCollected());
        choose(HealerDialogue.Choice.FIGHT);
        call("enterNextRoom");
        quitAndContinue();
        assertEquals("forest-boss", room());
        assertTrue(game.artifacts().bossElixirActive("forest-4"));
        assertEquals(4, stock().capacity());
        assertEquals(4, stock().count());
        level().bossDefeated();
        assertFalse(game.artifacts().bossElixirActive("forest-4"));
        assertEquals(3, stock().capacity());
    }

    /**
     * D304: a hero who buys the fireballs and is then sent back across levels for the coins the purchase left him short of keeps the fourth fireball in the
     * earlier level, with the coins held then; Restart Level there does not undo it.
     */
    private void boughtThenBackToAnEarlierLevel() throws Exception {
        toTheHealerShortOfOneCoin(); // forest-4 with all three of its caves taken: nothing lies in it any more, and the copse's coin still lies in forest-3
        set("coinsCollected", PRICE + FIREBALL_PRICE - 1); // both ingredients and ten coins: he buys the fireballs first and is left one coin short of the elixir's price
        choose(HealerDialogue.Choice.FIREBALLS);
        assertEquals(PRICE - 1, game.coinsCollected());
        assertEquals(4, stock().count());
        choose(HealerDialogue.Choice.RETURN);
        call("loadLevel");
        call("beginLevelPlay");
        assertEquals("forest-3", level().name, "the fireballs left him one coin short, nothing lies in forest-4 and the copse's coin still lies in forest-3: the way back leaves forest-4");
    }

    @Test void theFourthFireballGoesBackAcrossLevelsAndRestartLevelKeepsIt() throws Exception {
        boughtThenBackToAnEarlierLevel();
        assertTrue(stock().bonus());
        assertEquals(4, stock().capacity());
        assertEquals(4, stock().count());
        assertTrue(stock().levelBonus(), "the earlier level began with it");
        stock().spend();
        stock().spend();
        call("restartLevel");
        play();
        assertTrue(stock().bonus(), "the coins it cost are gone for good, so it is not given back");
        assertEquals(4, stock().count());
        assertEquals(PRICE - 1, game.coinsCollected(), "the coins held on entering the level, the purchase's five already gone");
    }

    @Test void theFourthFireballSurvivesWalkingOnToTheNextLevelAndAQuit() throws Exception {
        boughtThenBackToAnEarlierLevel();
        while (level().hasNextRoom()) call("enterNextRoom");
        finishLevel();
        call("loadLevel");
        assertEquals("forest-4", level().name);
        RoomSave saved = progress.room();
        assertNotNull(saved, "the save of the level's start with four fireballs reads whole");
        assertTrue(saved.fireballs() && saved.levelFireballs());
        assertEquals(4, saved.ammo());
        quitAndContinue();
        assertEquals("forest-4", level().name);
        assertTrue(stock().bonus());
        assertEquals(4, stock().count());
        call("restartLevel");
        play();
        assertTrue(stock().bonus(), "forest-4 began with it");
        assertEquals(4, stock().count());
    }

    @Test void theThreadsPullBackToTheHealerKeepsTheFourthFireballAcrossAQuit() throws Exception {
        boughtThenBackToAnEarlierLevel();
        set("coinsCollected", PRICE); // gathered again
        call("pullToHealer");
        call("loadLevel");
        call("beginLevelPlay");
        assertEquals("forest-4", level().name);
        assertTrue(stock().bonus());
        assertEquals(4, stock().count());
        assertFalse(level().canBuyFireballs(), "no second purchase");
        quitAndContinue();
        assertTrue(stock().bonus(), "the save of the room entered carries the purchase");
        assertEquals(4, stock().count());
        call("restartLevel");
        play();
        assertTrue(stock().bonus());
        assertEquals(4, stock().count());
    }

    /** D304: the meeting that goes on after a purchase does not greet the hero a second time. */
    @Test void aPurchaseInAnUnpaidMeetingGoesOnFromTheLineThatFitsTheCoinsLeft() throws Exception {
        startForestFourWithCoins(FIREBALL_PRICE);
        toTheHealer();
        HealerDialogue first = (HealerDialogue) get("healer");
        assertEquals("HEALER_GREETING", first.currentLine().name());
        choose(HealerDialogue.Choice.FIREBALLS);
        HealerDialogue after = (HealerDialogue) get("healer");
        assertNotSame(first, after);
        assertFalse(after.currentLine().name().contains("GREETING"), "no greeting again: " + after.currentLine());
        assertNotEquals("EDGARD_REPLY", after.currentLine().name());
        assertNotEquals("HEALER_RETURN_CHECK", after.currentLine().name());
        assertFalse(after.fireballsOffered());
        assertFalse(after.tiesThread());
    }

    /** D304 (the author): after the fireballs the elixir is still a choice, brewed only when chosen, and the fight with the fire alone is open. */
    @Test void theElixirIsNotBrewedByThePressThatEndsTheMeetingAfterTheFireballs() throws Exception {
        startForestFourWithCoins(PRICE + FIREBALL_PRICE);
        gatherToTheHealer();
        toTheHealer();
        choose(HealerDialogue.Choice.FIREBALLS);
        assertEquals(PRICE, game.coinsCollected());
        HealerDialogue meeting = (HealerDialogue) get("healer");
        meeting.setInstantText(true);
        meeting.update(HealerDialogue.OPEN_SECONDS);
        for (int press = 0; press < 8 && !meeting.choosing(); press++) {
            HealerDialogue.Choice taken = meeting.advance(com.jlogicsoftware.kimeria.localization.Language.ENGLISH);
            assertNull(taken, "no press brews it");
            if (taken != null) choose(taken); // as the game answers a press (interact -> chooseHealer): with the bug the elixir is bought here
        }
        assertTrue(meeting.choosing());
        assertEquals(List.of(HealerDialogue.Choice.BREW, HealerDialogue.Choice.FIGHT), meeting.choices());
        assertFalse(game.artifacts().bossElixirActive("forest-4"), "not bought until chosen");
        assertEquals(PRICE, game.coinsCollected());
        choose(HealerDialogue.Choice.FIGHT); // the fire alone
        assertFalse(game.artifacts().bossElixirActive("forest-4"));
        assertEquals(PRICE, game.coinsCollected());
        assertEquals(4, stock().count());
    }

    /** D304: the other order: the fireballs first, and the meeting that opens again can still brew with the six coins left. */
    @Test void theFireballsFirstLeaveTheElixirToBrew() throws Exception {
        startForestFourWithCoins(PRICE + FIREBALL_PRICE);
        gatherToTheHealer();
        toTheHealer();
        choose(HealerDialogue.Choice.FIREBALLS);
        assertEquals(PRICE, game.coinsCollected());
        assertTrue(level().canBrew(), "six coins and both ingredients");
        HealerDialogue meeting = (HealerDialogue) get("healer");
        assertFalse(meeting.paid());
        choose(HealerDialogue.Choice.BREW);
        assertEquals(0, game.coinsCollected());
        assertEquals(4, stock().count());
        assertTrue(game.artifacts().bossElixirActive("forest-4"));
    }

    /** D304: the way back across the boss's retry offer and the healer's return keep what was bought; only the boss ends it. */
    @Test void theFourthFireballGoesBackToTheForestWithTheHeroWhoReturnsForTheElixir() throws Exception {
        startForestFourWithCoins(FIREBALL_PRICE);
        toTheHealer();
        choose(HealerDialogue.Choice.FIREBALLS);
        stock().spend();
        choose(HealerDialogue.Choice.RETURN);
        assertTrue(stock().bonus(), "bought, and the boss still stands");
        assertEquals(3, stock().count());
        assertEquals(4, stock().capacity());
        quitAndContinue();
        assertTrue(stock().bonus(), "a room entered after the purchase saves it");
        assertEquals(3, stock().count());
    }

    @Test void theBossWithoutTheElixirCanStillSendHimBackAfterAContinue() throws Exception {
        startForestFourWithCoins(PRICE);
        walkTo("forest-roots");
        take(ItemType.MUSHROOM); // the Bat is missed
        toTheHealer();
        choose(HealerDialogue.Choice.FIGHT);
        call("enterNextRoom");
        quitAndContinue();
        for (int i = 0; i < 10; i++) level().playerDied();
        assertTrue(level().takeBossRetryOffer(), "deaths in the fight count (D183)");
        set("healer", HealerDialogue.bossRetry(true));
        choose(HealerDialogue.Choice.GATHER);
        quitAndContinue();
        assertEquals("forest-gorge", room(), "the way back (#959) is the last room that holds the Bat, not the first room");
        assertEquals(PRICE, game.coinsCollected());
        assertFalse(level().healerAhead(), "the gorge is far from the healer's room");
        take(ItemType.BAT);
        walkToTheHealersRoom();
        assertTrue(level().healerAhead());
        call("enterNextRoom");
        assertTrue(level().canBrew());
    }

    /**
     * Forest-4's caves taken in the room that holds them, the Mushroom and the Bat where they lie, up to the room before the boss: the first {@code caves} of
     * {@link #FOREST_4_DENS} (a den's room is its name without "-den").
     */
    private void gatherForestFour(int caves) throws Exception {
        for (;;) {
            take(ItemType.MUSHROOM);
            take(ItemType.BAT);
            for (int i = 0; i < caves; i++) {
                String den = FOREST_4_DENS.get(i);
                if (room().equals(den.substring(0, den.length() - "-den".length()))) { enterDen(den); assertEquals(1, take(ItemType.COIN)); leaveDen(den); }
            }
            if (level().healerAhead()) return;
            call("enterNextRoom");
        }
    }

    /**
     * A run that takes one coin from an earlier level into forest-3, the fork's coin there and the first {@code caves} of forest-4's three caves, and stands at the healer
     * short of coins: forest-3's copse coin (one) is left in forest-3, and with {@code caves} 3 nothing lies in forest-4 any more (one coin missing, the copse's), with 2
     * the third cave's coin still lies there and does not make up the two missing (D283, D305: forest-3 now holds two coins, forest-4 three, so the missing coin of a run
     * that took every cave is the one case where forest-3 alone makes it up).
     */
    private void toTheHealerShortOfCoins(int caves) throws Exception {
        progress.save(FOREST_3, 0, 0, RoomSave.levelStart("forest-3", 1, RangedStock.CAPACITY, List.of()));
        call("continueGame");
        play();
        walkTo("forest-fork");
        forkTrip();
        assertEquals(1 + FORK_DEN_COINS, game.coinsCollected());
        while (level().hasNextRoom()) call("enterNextRoom");
        finishLevel();
        call("loadLevel");
        assertEquals("forest-4", level().name);
        gatherForestFour(caves);
        assertEquals(1 + FORK_DEN_COINS + caves, game.coinsCollected());
        toTheHealer();
        assertFalse(level().priceMet());
    }

    private void toTheHealerShortOfOneCoin() throws Exception { toTheHealerShortOfCoins(3); }

    @Test void theWayBackCrossesIntoAnEarlierLevelForTheCoinsStillMissing() throws Exception {
        toTheHealerShortOfCoins(2);
        choose(HealerDialogue.Choice.RETURN);
        call("loadLevel");
        call("beginLevelPlay");
        assertEquals("forest-3", level().name, "forest-4's one coin still lying does not make up the two missing: the way back leaves it");
        assertEquals("forest-copse", room(), "the last room from which the missing coins can still be gathered");
        assertEquals(1 + FORK_DEN_COINS + 2, game.coinsCollected());
        assertEquals(FORK_DEN_COINS, level().forestCoinsSecured(), "the fork's coin, taken on the first pass, is taken: never twice");
        assertTrue(game.artifacts().hasIngredient(ItemType.BAT) && game.artifacts().hasIngredient(ItemType.MUSHROOM), "the ingredients go with him");
        copseTrip(COPSE_COINS);
        assertEquals(PRICE - 1, game.coinsCollected(), "the copse's coin is not the whole of it: the third cave of forest-4 holds the last");
        walkTo("forest-fork");
        enterDen(FORK_DEN);
        assertTrue(collectables(ItemType.COIN).isEmpty(), "the fork's den holds nothing the second time");
    }

    /**
     * With forest-3 holding two coins the copse's one no longer covers a shortage of two beyond forest-4's caves (D305): the way back goes on to forest-2, the nearest
     * earlier level that was walked and still holds coins, and lands in the last room of it that does (its verge, with its den).
     */
    @Test void theWayBackReachesForestTwoWhenForestThreeCannotMakeUpTheCoins() throws Exception {
        startAt(FOREST_2);
        set("gameStarted", true);
        while (level().hasNextRoom()) call("enterNextRoom"); // nothing taken in forest-2
        finishLevel();
        call("loadLevel");
        assertEquals("forest-3", level().name);
        walkTo("forest-fork");
        forkTrip();
        while (level().hasNextRoom()) call("enterNextRoom");
        finishLevel();
        call("loadLevel");
        assertEquals("forest-4", level().name);
        gatherForestFour(1);
        assertEquals(1 + 1, game.coinsCollected(), "the fork's coin and the noose den's: four missing, forest-4's other two caves hold two, forest-3's copse one");
        toTheHealer();
        choose(HealerDialogue.Choice.RETURN);
        call("loadLevel");
        call("beginLevelPlay");
        assertEquals("forest-2", level().name);
        assertEquals("forest-verge", room(), "the last room of forest-2 that still holds a coin");
        assertEquals(2, game.coinsCollected());
        assertTrue(game.artifacts().hasIngredient(ItemType.BAT) && game.artifacts().hasIngredient(ItemType.MUSHROOM));
    }

    /**
     * D305 moved the copse den's coins 37 and 39 and the fork den's coin 63 out of forest-3 (the maps keep 57 and 95, one coin a den). A save made on the old layout names the
     * moved ones as taken; the coins it holds are a number and stay, and the stale names match no object, so they secure nothing and break nothing.
     */
    @Test void aSaveThatHoldsTheMovedCoinsKeepsTheCountAndTheirNamesDoNoHarm() throws Exception {
        Set<RoomObject> moved = Set.of(new RoomObject(COPSE_DEN, 37), new RoomObject(COPSE_DEN, 39), new RoomObject(FORK_DEN, 63));
        progress.save(FOREST_3, 0, 0, new RoomSave("forest-3", "forest-fork", 0, 3, RangedStock.CAPACITY, RangedStock.CAPACITY, false, false, moved, Set.of(), List.of()));
        call("continueGame");
        play();
        assertEquals("forest-fork", room());
        assertEquals(3, game.coinsCollected(), "the three coins the old layout gave him are still in his purse");
        assertEquals(0, level().forestCoinsSecured(), "the moved names match no coin of the maps: none counts as secured here");
        forkTrip();
        assertEquals(4, game.coinsCollected(), "the fork's coin of today is still there to take: the stale name 63 hid nothing");
        quitAndContinue();
        assertEquals(4, game.coinsCollected());
        assertEquals(1, level().forestCoinsSecured(), "only a coin that exists is remembered");
    }

    /**
     * The same save one level on, as the run remembers an earlier level ({@code level:room/id}): at the healer of forest-4 the way back reads the stale names of forest-3
     * as nothing, and what really lies untaken there (the fork's coin, the copse's 57 being taken) decides where it lands (#959, D305).
     */
    @Test void theWayBackReadsTheMovedCoinsOfAnOldSaveAsNothingAndStaysSane() throws Exception {
        Set<String> earlier = Set.of("forest-3:" + RoomSave.RECORDED, "forest-3:" + COPSE_DEN + "/37", "forest-3:" + COPSE_DEN + "/57");
        progress.save(FOREST_4, 0, 0, RoomSave.levelStart("forest-4", 2, RangedStock.CAPACITY, List.of(), earlier));
        call("continueGame");
        play();
        assertEquals("forest-4", level().name);
        assertEquals(2, game.coinsCollected(), "the count the save held is kept");
        gatherToTheHealer(); // no cave of forest-4 is taken: five coins in reach, one short
        toTheHealer();
        assertFalse(level().priceMet());
        choose(HealerDialogue.Choice.RETURN);
        call("loadLevel");
        call("beginLevelPlay");
        assertEquals("forest-3", level().name, "forest-4 cannot make it up: the way back leaves it");
        assertEquals("forest-fork", room(), "the fork's coin is the one that lies untaken; the stale 37 makes no room of its own");
        assertEquals(2, game.coinsCollected());
        assertEquals(1, level().forestCoinsSecured(), "57 is remembered as taken, 37 matches nothing");
        forkTrip();
        assertEquals(3, game.coinsCollected());
        assertEquals(2, level().forestCoinsSecured());
    }

    /** The old save with the three moved coins, at the healer of forest-4: with its three caves in reach the way back stays in the level, no earlier level is needed. */
    @Test void theWayBackStaysInForestFourForAnOldSaveThatHeldTheMovedCoins() throws Exception {
        Set<String> earlier = Set.of("forest-3:" + RoomSave.RECORDED, "forest-3:" + COPSE_DEN + "/37", "forest-3:" + COPSE_DEN + "/39", "forest-3:" + FORK_DEN + "/63");
        progress.save(FOREST_4, 0, 0, RoomSave.levelStart("forest-4", 3, RangedStock.CAPACITY, List.of(), earlier));
        call("continueGame");
        play();
        assertEquals(3, game.coinsCollected());
        gatherToTheHealer();
        toTheHealer();
        assertFalse(level().priceMet(), "three held, the three caves untaken");
        choose(HealerDialogue.Choice.RETURN);
        call("loadLevel");
        call("beginLevelPlay");
        assertEquals("forest-4", level().name, "its own caves make up the three missing coins");
        assertEquals(3, game.coinsCollected());
    }

    /** The coin missing at the healer is the copse's alone, with every cave of forest-4 taken: forest-3 makes it up and the price is met there. */
    @Test void theWayBackLandsInTheLevelThatHoldsTheLastMissingCoin() throws Exception {
        toTheHealerShortOfOneCoin();
        choose(HealerDialogue.Choice.RETURN);
        call("loadLevel");
        call("beginLevelPlay");
        assertEquals("forest-3", level().name, "forest-4 holds no coin any more: the way back leaves it");
        assertEquals("forest-copse", room());
        assertEquals(PRICE - 1, game.coinsCollected());
        copseTrip(COPSE_COINS);
        assertEquals(PRICE, game.coinsCollected());
    }

    @Test void theWayBackStaysInTheHealersLevelWhenItsOwnCavesCanMakeUpTheCoins() throws Exception {
        startForestFourWithCoins(PRICE - 2);
        gatherToTheHealer();
        toTheHealer();
        assertFalse(level().priceMet());
        choose(HealerDialogue.Choice.RETURN);
        assertEquals("forest-4", level().name, "two missing, three lie in forest-4's caves: the way back stays here");
        assertTrue(java.util.List.of("forest-noose", "forest-logs", "forest-scar").contains(room()), "a room that holds a cave with a coin: " + room());
    }

    @Test void theWayBackAcrossLevelsSurvivesAQuit() throws Exception {
        toTheHealerShortOfOneCoin();
        choose(HealerDialogue.Choice.RETURN);
        call("loadLevel");
        call("beginLevelPlay");
        quitAndContinue();
        assertEquals("forest-3", level().name);
        assertEquals("forest-copse", room());
        assertEquals(PRICE - 1, game.coinsCollected());
        assertEquals(FORK_DEN_COINS, level().forestCoinsSecured());
        assertTrue(progress.room().recorded("forest-3"));
        assertEquals(PRICE, progress.room().healerPrice("forest-4"));
        call("restartLevel");
        play();
        assertEquals(FORK_DEN_COINS, level().forestCoinsSecured(), "Restart Level does not give back what an earlier visit took");
    }

    @Test void theSilverThreadPullsTheHeroToTheHealerWhenEverythingIsGathered() throws Exception {
        toTheHealerShortOfOneCoin();
        choose(HealerDialogue.Choice.RETURN);
        call("loadLevel");
        call("beginLevelPlay");
        assertFalse(threadDue(), "the copse's coin is still missing");
        copseTrip(COPSE_COINS);
        assertTrue(threadDue());
        call("pullToHealer"); // the black of the pull
        call("loadLevel");
        call("beginLevelPlay");
        assertEquals("forest-4", level().name);
        assertEquals("HEALER", String.valueOf(get("uiState")));
        assertTrue(level().healerAhead(), "the healer's room, at whose exit he stands");
        assertTrue(level().canBrew());
        HealerDialogue greeting = (HealerDialogue) get("healer");
        assertEquals("HEALER_RETURN_GREETING", greeting.currentLine().name(), "he has been met: the thread brings Edgard back to a friend, not a stranger");
        assertFalse(greeting.tiesThread());
    }

    @Test void theSilverThreadsGreetingSurvivesAQuitDuringTheMeeting() throws Exception {
        toTheHealerShortOfOneCoin();
        choose(HealerDialogue.Choice.RETURN);
        call("loadLevel");
        call("beginLevelPlay");
        copseTrip(COPSE_COINS);
        call("pullToHealer");
        call("loadLevel"); // the level is saved here, before the meeting begins
        quitAndContinue();
        walkToTheHealersRoom();
        assertTrue(level().beginPreBossHealerMeeting(), "a return visit");
    }

    @Test void theThreadPullsOnEnteringARoomNeverBesideACavesPortal() throws Exception {
        toTheHealerShortOfOneCoin();
        choose(HealerDialogue.Choice.RETURN);
        call("loadLevel");
        call("beginLevelPlay");
        set("threadPending", false);
        copseTrip(COPSE_COINS);
        assertFalse((boolean) get("threadPending"), "the way out of a cave is mid-room: the thread waits for the next room");
        call("enterNextRoom");
        assertTrue((boolean) get("threadPending"));
        assertTrue(threadDue());
    }

    @Test void restartLevelForgetsAHealerMetInTheRestartedLevel() throws Exception {
        startForestFourWithCoins(PRICE);
        walkTo("forest-roots");
        take(ItemType.MUSHROOM);
        toTheHealer();
        choose(HealerDialogue.Choice.RETURN);
        assertEquals("forest-4", get("metHealerLevel"));
        call("restartLevel");
        play();
        assertNull(get("metHealerLevel"), "the rebuilt level has not met him: no thread, as after a quit and Continue");
        assertFalse(threadDue());
    }

    @Test void aWayBackThatFindsNoLevelWritesNothingIntoTheRunsMemory() throws Exception {
        startForestFourWithCoins(2);
        Method back = KimeriaGame.class.getDeclaredMethod("goBackAcrossLevels");
        back.setAccessible(true);
        assertFalse((boolean) back.invoke(game), "no earlier level was recorded");
        assertTrue(((Set<?>) get("memory")).isEmpty());
    }

    @Test void theSilverThreadWorksInsideTheHealersLevelToo() throws Exception {
        startForestFourWithCoins(PRICE);
        walkTo("forest-roots");
        take(ItemType.MUSHROOM); // the Bat is missed
        toTheHealer();
        choose(HealerDialogue.Choice.RETURN);
        assertEquals("forest-gorge", room());
        assertFalse(threadDue(), "the Bat is still missing");
        take(ItemType.BAT);
        call("enterNextRoom"); // the gorge's gain is secured as it is left
        assertTrue(threadDue());
        call("pullToHealer");
        assertEquals("HEALER", String.valueOf(get("uiState")));
        assertTrue(level().healerAhead());
        assertTrue(level().canBrew());
        assertTrue(game.artifacts().hasIngredient(ItemType.BAT));
    }

    private boolean threadDue() throws Exception {
        Method m = KimeriaGame.class.getDeclaredMethod("threadDue");
        m.setAccessible(true);
        return (boolean) m.invoke(game);
    }

    @Test void theHealerRemembersTheFirstMeetingAfterAContinue() throws Exception {
        startAt(FOREST_4);
        toTheHealer();
        choose(HealerDialogue.Choice.RETURN);
        quitAndContinue();
        walkToTheHealersRoom();
        assertTrue(level().beginPreBossHealerMeeting());
    }

    /** Every coin of forest-1 (three) and forest-2 (three), the main ways and the caves, then forest-3's two: eight, the price six, so two stay (D230, D305). */
    @Test void coinsOfTheWholeForestPayAndTheSurplusStays() throws Exception {
        startAt(FOREST_1);
        set("gameStarted", true);
        while (level().hasNextRoom()) { takeEverythingHere(); call("enterNextRoom"); }
        takeEverythingHere();
        assertEquals(3, game.coinsCollected(), "forest-1's tree room, its hive cave and its tree cave");
        finishLevel();
        call("loadLevel");
        assertEquals("forest-2", level().name);
        while (level().hasNextRoom()) { takeEverythingHere(); call("enterNextRoom"); }
        takeEverythingHere();
        assertEquals(3 + 3, game.coinsCollected(), "forest-2's canopy, its verge den and its weir den");
        finishLevel();
        call("loadLevel");
        assertEquals("forest-3", level().name);
        gatherToTheFork();
        forkTrip();
        assertEquals(6 + LEVEL_COINS, game.coinsCollected());
        walkTo("forest-brow");
        finishLevel(); // forest-3's exit, then forest-4
        call("loadLevel");
        assertEquals("forest-4", level().name);
        assertEquals(6 + LEVEL_COINS, game.coinsCollected(), "the coins of the whole Forest go with him");
        gatherToTheHealer();
        toTheHealer();
        assertTrue(level().canBrew());
        choose(HealerDialogue.Choice.BREW);
        assertEquals(6 + LEVEL_COINS - PRICE, game.coinsCollected(), "the surplus stays");
    }

    /** Coins cross every level of the run, which is right only while every level is the Forest: a second stage must decide what the first one's coins buy. */
    @Test void everyLevelIsTheForestAndItsElevenCoinsPayForTheElixirAndTheFireballs() throws Exception {
        for (String name : KimeriaGame.levelNames()) assertTrue(name.startsWith("forest-"), name);
        int total = 0;
        for (int index : new int[]{FOREST_1, FOREST_2, FOREST_3, FOREST_4}) {
            startAt(index);
            total += level().forestCoinTotal();
            if (index == FOREST_1 || index == FOREST_2) assertEquals(3, level().forestCoinTotal(), "one coin a main way and two caves (D305)");
            if (index == FOREST_3) assertEquals(LEVEL_COINS, level().forestCoinTotal());
            if (index == FOREST_4) {
                assertEquals(PRICE, level().coinPrice());
                assertEquals(FIREBALL_PRICE, level().fireballPrice(), "the healer sells his fireballs for the coins the elixir leaves (D304)");
                assertEquals(3, level().forestCoinTotal(), "the healer's level holds three coins in its caves, none of them needed for the price (D283)");
            }
            prefs.clear(); prefs.flush(); boot();
        }
        assertEquals(PRICE + FIREBALL_PRICE, total, "the earlier levels hold eight and forest-4's caves three: the elixir's six and the fireballs' five are all of them (D283, D304)");
    }

    @Test void anIngredientOfAnEarlierLevelCountsAndSurvivesTheQuit() throws Exception {
        startAt(FOREST_1);
        game.artifacts().collect("forest-1", new RoomObject("forest-1-mob", 1), ItemType.MUSHROOM);
        level().keepPickups();
        finishLevel();
        quitAndContinue();
        assertTrue(game.artifacts().hasIngredient(ItemType.MUSHROOM));
        call("restartLevel");
        play();
        assertTrue(game.artifacts().hasIngredient(ItemType.MUSHROOM), "Restart Level keeps what came from before it");
    }

    @Test void restartLevelFindsAnEarlierLevelsIngredientAgainAfterItWasPaidAndTheGameQuit() throws Exception {
        startAt(FOREST_1);
        game.artifacts().collect("forest-1", new RoomObject("forest-1-mob", 1), ItemType.MUSHROOM);
        level().keepPickups();
        finishLevel();
        call("loadLevel");
        finishLevel();
        call("loadLevel");
        finishLevel(); // forest-3's exit, then forest-4
        set("coinsCollected", PRICE);
        call("loadLevel");
        assertEquals("forest-4", level().name);
        gatherToTheHealer();
        toTheHealer();
        choose(HealerDialogue.Choice.BREW);
        assertEquals(List.of(ItemType.MUSHROOM), game.artifacts().items().stream().map(ArtifactInventory.Pickup::type).toList(), "one of each is paid");
        choose(HealerDialogue.Choice.FIGHT);
        call("enterNextRoom");
        quitAndContinue();
        assertEquals(1, game.artifacts().items().size());
        assertTrue(game.artifacts().bossElixirActive("forest-4"));
        call("restartLevel");
        quitAndContinue(); // closed while the level loads: the restart holds
        assertEquals("forest-hush", room());
        assertTrue(game.artifacts().hasIngredient(ItemType.MUSHROOM));
        assertFalse(game.artifacts().bossElixirActive("forest-4"));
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

    // ---- D286: a save of a form before this one is no save ----

    /** The three forms a player's browser may still hold: before forest-0 (no order key), before and after the rooms moved (order 2). Their rooms, taken coins and den marks read as nothing. */
    @Test void aSaveOfAnOlderFormOffersNoContinueAndTheGameStartsAnew() throws Exception {
        for (int order : new int[]{0, 1, 2, Settings.LEVEL_ORDER + 1}) for (String room : List.of("",
            "1|forest-2|forest-fork|1|5|2|1|1|0|39,87,95,96|193|forest-2:94:BAT:0,forest-2:1767:PAGE:4", "1|forest-3|forest-boss|1|0|2|1|1|1|37,39||forest-3:94:BAT:0")) {
            prefs.putInteger(Settings.KEY_NEXT_LEVEL, FOREST_3);
            if (order > 0) prefs.putInteger(Settings.KEY_LEVEL_ORDER, order);
            if (!room.isEmpty()) prefs.putString(Settings.KEY_ROOM_SAVE, room);
            prefs.putString(Settings.KEY_SIDE_TRIP, FOREST_2 + ":" + COPSE_DEN);
            prefs.flush();
            boot();
            assertFalse(progress.exists(), order + " " + room);
            assertNull(progress.room());
            assertEquals("", progress.sideTrip());
            call("continueGame"); // even called, it opens nothing of the old run
            startAt(FOREST_1);
            assertEquals("forest-1-mob", room());
            assertEquals(0, game.coinsCollected());
            assertTrue(game.artifacts().items().isEmpty());
            prefs.clear(); prefs.flush(); boot();
        }
    }

    /** The index is of today's order, only the room text is of the old form: the level opens at its start. */
    @Test void aRoomTextOfTheOldFormOpensTheLevelAtItsStart() throws Exception {
        progress.save(FOREST_3);
        prefs.putString(Settings.KEY_ROOM_SAVE, "1|forest-3|forest-fork|1|5|2|1|1|0|39,87|193|");
        prefs.flush();
        quitAndContinue();
        assertEquals("forest-3", level().name);
        assertEquals("forest-nest", room());
        assertEquals(0, game.coinsCollected());
    }

    /** #1010: quit inside the verge's den and continue. The hero stands on the floor of the verge, in no wall, and stays there. */
    @Test void aSaveMadeInTheVergesDenContinuesOnTheVergesFloor() throws Exception {
        startAt(FOREST_2);
        walkTo("forest-verge");
        enterDen("forest-verge-den");
        assertEquals("forest-verge-den", progress.sideTrip());
        quitAndContinue();
        assertEquals("forest-verge", room());
        set("touchControls", harness.game().touch()); // the hero reads it as he plays
        Level level = level();
        var bounds = level.ground.bounds();
        for (int f = 0; f <= 60; f++) {
            var body = level.player.hitboxBounds();
            assertTrue(bounds.contains(body), "in the room in frame " + f + ": " + body);
            assertEquals(304, body.y + body.height, .01f, "feet on the floor in frame " + f);
            assertFalse(level.atDoor() || level.player.isGotHit(), "in no door, unhurt in frame " + f);
            level.update(HeadlessLevelHarness.STEP);
        }
    }

    /** The last room of forest-2 (#952) leads to forest-3, whose first room is the next one saved. */
    @Test void theVergeLeadsToForestThree() throws Exception {
        startAt(FOREST_2);
        walkTo("forest-verge");
        assertFalse(level().hasNextRoom());
        finishLevel();
        assertEquals(FOREST_3, progress.nextLevelIndex());
        quitAndContinue();
        assertEquals("forest-nest", room());
    }

    /** A won game clears its save after the ending; until then the last save is the boss's room. */
    @Test void aSaveOfAWonFightWhoseEndingWasNotReachedContinuesAtTheBoss() throws Exception {
        progress.save(FOREST_4, 0, 0, new RoomSave("forest-4", "forest-boss", 1, 0, 2, 1, true, false, Set.of(), Set.of(), List.of()));
        quitAndContinue();
        level().bossDefeated(); // CampaignFlowTest: the ending itself keeps the save until it has faded
        quitAndContinue();
        assertEquals("forest-4", level().name);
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
        assertTrue(found >= 1, "the deadfall's page at the least");
        quitAndContinue();
        assertEquals(found, level().finds().pagesFound(), "a Continue brings this level's pages back per level, from the room save");
        assertEquals(1, level().finds().pagesTotal());
        while (level().hasNextRoom()) { takeEverythingHere(); call("enterNextRoom"); }
        takeEverythingHere();
        assertEquals(new com.jlogicsoftware.kimeria.world.LevelFinds(1, 1, 3, 3), salute(), "the page found before the Continue is counted once, with the others");
    }

    /** A coin picked up in forest-3 and spent at the healer in forest-4 is still a find of forest-3: its count survives the payment, the level change and a Continue (the intent of #980, D262). */
    @Test void aCoinSpentAtTheHealerStillCountsAsFoundWhereItWasPickedUp() throws Exception {
        progress.save(FOREST_3, 0, 0, RoomSave.levelStart("forest-3", PRICE - LEVEL_COINS, RangedStock.CAPACITY, List.of()));
        call("continueGame");
        play();
        assertEquals(PRICE - LEVEL_COINS, game.coinsCollected());
        gatherToTheFork();
        forkTrip();
        walkTo("forest-brow");
        assertEquals(PRICE, game.coinsCollected(), "the four coins brought in and the two of forest-3");
        assertEquals(LEVEL_COINS, level().finds().coinsFound());
        finishLevel();
        call("loadLevel");
        assertEquals("forest-4", level().name);
        gatherToTheHealer();
        toTheHealer();
        choose(HealerDialogue.Choice.BREW);
        assertEquals(0, game.coinsCollected(), "the purse is empty");
        assertEquals(0, level().finds().coinsFound(), "forest-4's own three coins lie untaken in its caves: nothing found here");
        for (boolean continued : new boolean[]{false, true}) {
            if (continued) quitAndContinue();
            set("currentLevelIndex", FOREST_3);
            call("loadLevel");
            assertEquals("forest-3", level().name);
            assertEquals(LEVEL_COINS, level().finds().coinsFound(), "the coins found in forest-3 stay found after they were spent" + (continued ? ", across a Continue" : ""));
            assertEquals(LEVEL_COINS, level().finds().coinsTotal());
        }
    }

    /** The healer stands in forest-4, whose own three coins lie in its caves and are not needed for the price (D283): the coins of the earlier levels in the purse are not finds of that level, spent or not (D262, #959). */
    @Test void aCoinSpentAtTheHealerIsNotAFindOfTheHealersLevel() throws Exception {
        startForestFourWithCoins(PRICE);
        gatherToTheHealer();
        toTheHealer();
        assertEquals(0, level().finds().coinsFound(), "the purse carried in is not found here");
        choose(HealerDialogue.Choice.BREW);
        assertEquals(0, game.coinsCollected(), "the purse is empty");
        assertEquals(0, level().finds().coinsFound(), "the coins spent do not turn into finds of this level");
        assertEquals(3, level().finds().coinsTotal(), "forest-4's three coins lie in its caves, none of them taken");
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
        assertTrue(game.artifacts().contains("forest-2", new RoomObject("forest-burrow-cave", BURROW_CAVE_PAGE)), "and it is the burrow cave's page that is held");
        while (level().hasNextRoom()) { takeEverythingHere(); call("enterNextRoom"); }
        takeEverythingHere();
        assertEquals(new com.jlogicsoftware.kimeria.world.LevelFinds(2, 2, 3, 3), salute());
    }
}
