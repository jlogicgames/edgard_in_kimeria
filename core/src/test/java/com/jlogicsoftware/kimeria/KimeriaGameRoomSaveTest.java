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
    private static final int FOREST_1 = 1, FOREST_2 = 2, FOREST_3 = 3, FOREST_4 = 4, PRICE = 6;
    /** The coins of forest-3 (#947, D243): three in the copse's side room are in hand at the fork, two more lie in the fork's side room; forest-4, which sells the elixir, holds three in its own caves (D283), and the sixth of the price comes from an earlier level. */
    private static final int COPSE_COINS = 3, FORK_DEN_COINS = 2, COINS_AT_THE_FORK = COPSE_COINS, LEVEL_COINS = COPSE_COINS + FORK_DEN_COINS;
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
        game.loadNextLevel(); // forest-2's start
        quitAndContinue();
        assertEquals("forest-entry", room());
        assertEquals(1, game.coinsCollected());
        game.loadNextLevel(); // forest-3's start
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
     * A run that holds no coin at the start of forest-3 and takes the fork's two only, then one coin of forest-4's noose den: the copse's three
     * are left in forest-3, and forest-4's other two caves hold two more, which do not make up the price (3 short, 2 left here): the way back
     * leaves forest-4 (D283: forest-4 now holds three coins of its own).
     */
    private void toTheHealerShortOfThreeCoins() throws Exception {
        progress.save(FOREST_3, 0, 0, RoomSave.levelStart("forest-3", 0, RangedStock.CAPACITY, List.of()));
        call("continueGame");
        play();
        walkTo("forest-fork");
        forkTrip();
        assertEquals(FORK_DEN_COINS, game.coinsCollected());
        while (level().hasNextRoom()) call("enterNextRoom");
        game.loadNextLevel();
        call("loadLevel");
        assertEquals("forest-4", level().name);
        walkTo("forest-noose");
        enterDen(NOOSE_DEN);
        assertEquals(1, take(ItemType.COIN));
        leaveDen(NOOSE_DEN);
        assertEquals(1 + FORK_DEN_COINS, game.coinsCollected());
        gatherToTheHealer();
        toTheHealer();
        assertFalse(level().priceMet());
    }

    @Test void theWayBackCrossesIntoAnEarlierLevelForTheCoinsStillMissing() throws Exception {
        toTheHealerShortOfThreeCoins();
        choose(HealerDialogue.Choice.RETURN);
        call("loadLevel");
        call("beginLevelPlay");
        assertEquals("forest-3", level().name, "forest-4's two coins still lying do not make up the three missing: the way back leaves it");
        assertEquals("forest-copse", room(), "the last room from which the three missing coins can still be gathered");
        assertEquals(1 + FORK_DEN_COINS, game.coinsCollected());
        assertEquals(FORK_DEN_COINS, level().forestCoinsSecured(), "the fork's coins, taken on the first pass, are taken: never twice");
        assertTrue(game.artifacts().hasIngredient(ItemType.BAT) && game.artifacts().hasIngredient(ItemType.MUSHROOM), "the ingredients go with him");
        copseTrip(COPSE_COINS);
        assertEquals(PRICE, game.coinsCollected());
        walkTo("forest-fork");
        enterDen(FORK_DEN);
        assertTrue(collectables(ItemType.COIN).isEmpty(), "the fork's den holds nothing the second time");
    }

    /** The author's decision of 2026-12-13 (D283, amends D230, D243): the way back leads to the room from which what the elixir still needs can be gathered, forest-4's own caves included. */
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
        toTheHealerShortOfThreeCoins();
        choose(HealerDialogue.Choice.RETURN);
        call("loadLevel");
        call("beginLevelPlay");
        quitAndContinue();
        assertEquals("forest-3", level().name);
        assertEquals("forest-copse", room());
        assertEquals(1 + FORK_DEN_COINS, game.coinsCollected());
        assertEquals(FORK_DEN_COINS, level().forestCoinsSecured());
        assertTrue(progress.room().recorded("forest-3"));
        assertEquals(PRICE, progress.room().healerPrice("forest-4"));
        call("restartLevel");
        play();
        assertEquals(FORK_DEN_COINS, level().forestCoinsSecured(), "Restart Level does not give back what an earlier visit took");
    }

    @Test void theSilverThreadPullsTheHeroToTheHealerWhenEverythingIsGathered() throws Exception {
        toTheHealerShortOfThreeCoins();
        choose(HealerDialogue.Choice.RETURN);
        call("loadLevel");
        call("beginLevelPlay");
        assertFalse(threadDue(), "three coins are still missing");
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
        toTheHealerShortOfThreeCoins();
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
        toTheHealerShortOfThreeCoins();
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
        forkTrip();
        assertEquals(2 + LEVEL_COINS, game.coinsCollected());
        walkTo("forest-brow");
        game.loadNextLevel(); // the chapter spread opens here, then forest-4
        call("loadLevel");
        assertEquals("forest-4", level().name);
        assertEquals(2 + LEVEL_COINS, game.coinsCollected(), "the coins of the whole Forest go with him");
        gatherToTheHealer();
        toTheHealer();
        assertTrue(level().canBrew());
        choose(HealerDialogue.Choice.BREW);
        assertEquals(2 + LEVEL_COINS - PRICE, game.coinsCollected());
    }

    /** Coins cross every level of the run, which is right only while every level is the Forest: a second stage must decide what the first one's coins buy. */
    @Test void everyLevelIsTheForestAndTheForestHoldsTwoCoinsMoreThanThePrice() throws Exception {
        for (String name : KimeriaGame.levelNames()) assertTrue(name.startsWith("forest-"), name);
        int total = 0;
        for (int index : new int[]{FOREST_1, FOREST_2, FOREST_3, FOREST_4}) {
            startAt(index);
            total += level().forestCoinTotal();
            if (index == FOREST_3) assertEquals(LEVEL_COINS, level().forestCoinTotal());
            if (index == FOREST_4) {
                assertEquals(PRICE, level().coinPrice());
                assertEquals(3, level().forestCoinTotal(), "the healer's level holds three coins in its caves, none of them needed for the price (D283)");
            }
            prefs.clear(); prefs.flush(); boot();
        }
        assertEquals(PRICE + 2 + 3, total, "the earlier levels hold eight, two may be skipped (D230, D243); forest-4's three caves hold three more beyond the price (D283)");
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
        call("loadLevel");
        game.loadNextLevel(); // forest-3's exit: the chapter spread, then forest-4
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

    // ---- D243: a save written before forest-2 was split, and before the boss, the healer and the ingredients left forest-3 for forest-4 ----

    /** A save as the build before the split wrote it: level index 2, the room in forest-2. */
    private void oldSave(String room, int coins, boolean elixir, Set<Integer> taken, Set<Integer> defeated, List<ArtifactInventory.Pickup> pickups) {
        progress.save(FOREST_2, 0, 0, new RoomSave("forest-2", room, 1, coins, 2, 1, true, elixir, taken, defeated, pickups));
        assertEquals(FOREST_2, prefs.getInteger(Settings.KEY_NEXT_LEVEL));
    }

    private static final ArtifactInventory.Pickup OLD_BAT = new ArtifactInventory.Pickup("forest-2", 94, ItemType.BAT),
        OLD_MUSHROOM = new ArtifactInventory.Pickup("forest-2", 95, ItemType.MUSHROOM), OLD_PAGE = new ArtifactInventory.Pickup("forest-2", 1767, ItemType.PAGE, 4);

    @Test void anOldSaveInAMovedRoomContinuesInForestThreeInThatRoomWithWhatItHeld() throws Exception {
        for (String room : List.of("forest-glade", "forest-ridge", "forest-copse", "forest-fork")) {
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
                assertTrue(collectables(ItemType.BAT).isEmpty(), "forest-3 holds no Bat");
                assertEquals(1, level().forestCoinsSecured(), "one of the copse den's three (the fourth id, 87, no longer lies on the map)");
            }
            assertTrue(game.artifacts().secured().contains(new ArtifactInventory.Pickup("forest-4", 94, ItemType.BAT)), "the Bat is the one of forest-4 now, found");
            call("restartLevel");
            play();
            assertEquals("forest-nest", room());
            assertEquals(3, game.coinsCollected(), "the level's start holds all but the two coins that lie in forest-3 again");
            assertEquals(2, stock().count());
            assertTrue(game.artifacts().hasIngredient(ItemType.BAT), "the Bat belongs to forest-4, whose own Restart Level gives it back");
            assertEquals(1 << 3, game.artifacts().pagesMask());
            prefs.clear(); prefs.flush(); boot();
        }
    }

    /** The boss room, the healer and the two ingredients left forest-3 for forest-4: a save in the boss room, from before either split, continues there. */
    @Test void anOldSaveInTheBossRoomContinuesInForestFourWithTheSavesItHeld() throws Exception {
        oldSave("forest-boss", 5, false, Set.of(39, 87, 96), Set.of(193), List.of(OLD_BAT, OLD_MUSHROOM, OLD_PAGE));
        for (int i = 0; i < 2; i++) { // the second time from the save that Continue itself wrote
            quitAndContinue();
            assertEquals(FOREST_4, get("currentLevelIndex"));
            assertEquals("forest-4", level().name);
            assertEquals("forest-boss", room());
            assertEquals(FOREST_4, prefs.getInteger(Settings.KEY_NEXT_LEVEL), "written anew as a forest-4 save");
            assertEquals(5, game.coinsCollected());
            assertTrue(game.artifacts().hasIngredient(ItemType.BAT) && game.artifacts().hasIngredient(ItemType.MUSHROOM));
            assertEquals(1 << 3, game.artifacts().pagesMask());
        }
        call("restartLevel");
        play();
        assertEquals("forest-hush", room());
        assertEquals(5, game.coinsCollected(), "the run starts forest-4 holding every coin it took before");
        assertTrue(game.artifacts().items().isEmpty(), "and the two ingredients lie in the roots and the gorge again");
    }

    /** A save of the build before the split of forest-3: the level index is forest-3, the room its boss's. */
    /** An old save in forest-3's boss room, short of coins, can still gather them: the move records forest-3 for the healer's way back (#959). */
    @Test void anOldSaveInTheBossRoomShortOfCoinsCanStillGoBackForThem() throws Exception {
        oldSave("forest-boss", 2, false, Set.of(39, 96), Set.of(), List.of(OLD_BAT, OLD_MUSHROOM));
        quitAndContinue();
        assertEquals("forest-4", level().name);
        Method back = KimeriaGame.class.getDeclaredMethod("goBackAcrossLevels");
        back.setAccessible(true);
        assertTrue((boolean) back.invoke(game), "forest-4's three lying coins fall one short of the four missing: the way back leads into forest-3");
        assertEquals(FOREST_3, get("currentLevelIndex"));
        play();
        assertEquals("forest-3", level().name);
        assertEquals(2, game.coinsCollected());
        assertTrue(level().keptPickups().contains(39), "what he took stays taken: never twice");
    }

    /** An old save made in forest-2's boss room: the way back counts forest-4's three coins, forest-3's and the coin still lying in forest-2 (id 64). */
    @Test void anOldSaveInForestTwosBossRoomShortOfCoinsReachesForestTwosUntakenCoin() throws Exception {
        for (boolean tookTheCoin : new boolean[]{false, true}) {
            oldSave("forest-boss", 0, false, tookTheCoin ? Set.of(37, 39, 63, 64, 96, 6806) : Set.of(37, 39, 63, 96, 6806), Set.of(), List.of(OLD_BAT, OLD_MUSHROOM));
            quitAndContinue();
            assertEquals("forest-4", level().name);
            Method back = KimeriaGame.class.getDeclaredMethod("goBackAcrossLevels");
            back.setAccessible(true);
            // the run holds none; forest-4 holds 3 coins in its caves (D283) and forest-3 still holds 57 and 95 (2 coins; 37 is taken): the price needs 1 more, which only forest-2's coin 64 makes up, and only when untaken (6806, the verge den's coin, is taken in both saves so that 64 is the one coin left to decide)
            assertEquals(!tookTheCoin, (boolean) back.invoke(game), "taken coin 64: " + tookTheCoin);
            if (!tookTheCoin) {
                assertEquals(FOREST_2, get("currentLevelIndex"));
                play();
                assertEquals("forest-2", level().name);
                assertEquals(1, level().untakenCoins(), "coin 64 lies there");
            }
            prefs.clear(); prefs.flush(); boot();
        }
    }

    /** The old Mushroom was object 95 of the den: its id is not a coin taken, and today's den coin of that id is still there. */
    @Test void anOldSaveThatTookTheMushroomStillFindsTheForkDensCoinOf95() throws Exception {
        oldSave("forest-fork", 5, false, Set.of(39, 87, 95, 96), Set.of(), List.of(OLD_BAT, OLD_MUSHROOM));
        quitAndContinue();
        assertEquals("forest-3", level().name);
        assertFalse(level().keptPickups().contains(95), "the Mushroom's id is not a coin");
        enterDen(FORK_DEN);
        assertEquals(FORK_DEN_COINS, collectables(ItemType.COIN).size(), "both coins of the den lie there");
    }

    private void forestThreeSave(String room, int coins, boolean elixir, List<ArtifactInventory.Pickup> pickups) {
        progress.save(FOREST_3, 0, 0, new RoomSave("forest-3", room, 1, coins, 2, 1, true, elixir, Set.of(37, 39, 57, 63, 87, 96), Set.of(), pickups));
        assertEquals(FOREST_3, prefs.getInteger(Settings.KEY_NEXT_LEVEL));
    }

    private static final ArtifactInventory.Pickup FOREST_3_BAT = new ArtifactInventory.Pickup("forest-3", 94, ItemType.BAT),
        FOREST_3_MUSHROOM = new ArtifactInventory.Pickup("forest-3", 95, ItemType.MUSHROOM);

    @Test void aForestThreeSaveInTheBossRoomContinuesInForestFourWithThePaidElixir() throws Exception {
        forestThreeSave("forest-boss", 0, true, List.of(FOREST_3_BAT, FOREST_3_MUSHROOM));
        for (int i = 0; i < 2; i++) {
            quitAndContinue();
            assertEquals(FOREST_4, get("currentLevelIndex"));
            assertEquals("forest-4", level().name);
            assertEquals("forest-boss", room());
            assertNotNull(level().boss());
            assertEquals(0, game.coinsCollected());
            assertTrue(game.artifacts().bossElixirActive("forest-4"));
            assertFalse(level().healerAhead());
            assertTrue(game.artifacts().items().isEmpty(), "paid");
        }
        call("restartLevel");
        play();
        assertEquals("forest-hush", room());
        assertEquals(PRICE, game.coinsCollected(), "what he paid is his again at the level's start");
        assertFalse(game.artifacts().bossElixirActive("forest-4"));
    }

    @Test void aForestThreeSaveInAnotherRoomStaysAndKeepsItsIngredientsAsForestFoursOwn() throws Exception {
        forestThreeSave("forest-fork", PRICE, false, List.of(FOREST_3_BAT, FOREST_3_MUSHROOM));
        quitAndContinue();
        assertEquals(FOREST_3, get("currentLevelIndex"));
        assertEquals("forest-3", level().name);
        assertEquals("forest-fork", room());
        assertTrue(game.artifacts().hasIngredient(ItemType.BAT) && game.artifacts().hasIngredient(ItemType.MUSHROOM));
        assertTrue(game.artifacts().secured().containsAll(List.of(new ArtifactInventory.Pickup("forest-4", 94, ItemType.BAT), new ArtifactInventory.Pickup("forest-4", 95, ItemType.MUSHROOM))));
        walkTo("forest-brow");
        game.loadNextLevel();
        call("loadLevel");
        assertEquals("forest-4", level().name);
        assertTrue(collectables(ItemType.MUSHROOM).isEmpty() && collectables(ItemType.BAT).isEmpty(), "found already: nothing is there twice");
        toTheHealer();
        assertTrue(level().canBrew());
    }

    @Test void anOldSaveInTheForkKeepsTheWholeElixirInReach() throws Exception {
        oldSave("forest-fork", PRICE, false, Set.of(37, 39, 57, 63, 87, 96), Set.of(), List.of(OLD_BAT, OLD_MUSHROOM));
        quitAndContinue();
        assertEquals("forest-3", level().name);
        assertTrue(collectables(ItemType.MUSHROOM).isEmpty() && collectables(ItemType.BAT).isEmpty(), "nothing is there twice");
        walkTo("forest-brow");
        game.loadNextLevel(); // forest-3's end, then forest-4, where the healer is
        call("loadLevel");
        assertEquals("forest-4", level().name);
        assertTrue(collectables(ItemType.MUSHROOM).isEmpty() && collectables(ItemType.BAT).isEmpty(), "the two ingredients he holds are not there again");
        toTheHealer();
        assertTrue(level().canBrew());
        choose(HealerDialogue.Choice.BREW);
        assertEquals(0, game.coinsCollected());
        assertTrue(game.artifacts().bossElixirActive("forest-4"));
    }

    @Test void anOldSaveInTheBossRoomKeepsThePaidElixir() throws Exception {
        oldSave("forest-boss", 1, true, Set.of(37, 39, 57, 63, 87, 96), Set.of(), List.of(OLD_BAT, OLD_MUSHROOM));
        quitAndContinue();
        assertEquals("forest-4", level().name);
        assertEquals("forest-boss", room());
        assertNotNull(level().boss());
        assertTrue(game.artifacts().bossElixirActive("forest-4"));
        assertFalse(level().healerAhead());
        assertTrue(game.artifacts().items().isEmpty());
        call("restartLevel");
        play();
        assertEquals(1 + PRICE, game.coinsCollected(), "the coin he holds and the six he paid: the start of forest-4 has them all");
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
        var bounds = level.currentRoomBounds();
        for (int f = 0; f <= 60; f++) {
            var body = level.player.hitboxBounds();
            assertTrue(bounds.contains(body), "in the room in frame " + f + ": " + body);
            assertEquals(304, body.y + body.height, .01f, "feet on the floor in frame " + f);
            assertFalse(level.atDoor() || level.player.isGotHit(), "in no door, unhurt in frame " + f);
            level.update(HeadlessLevelHarness.STEP);
        }
    }

    @Test void anOldSaveInARoomThatStayedContinuesThereAndItsBatIsTheOneOfForestFour() throws Exception {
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
            assertTrue(game.artifacts().secured().contains(new ArtifactInventory.Pickup("forest-4", 94, ItemType.BAT)), room + ": it is the Bat of forest-4, whose gorge then holds none");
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
        assertEquals(new com.jlogicsoftware.kimeria.world.LevelFinds(1, 1, 1, 1), salute(), "the page found before the Continue is counted once, with the others");
    }

    /** A coin picked up in forest-3 and spent at the healer in forest-4 is still a find of forest-3: its count survives the payment, the level change and a Continue (the intent of #980, D262). */
    @Test void aCoinSpentAtTheHealerStillCountsAsFoundWhereItWasPickedUp() throws Exception {
        progress.save(FOREST_3, 0, 0, RoomSave.levelStart("forest-3", 1, RangedStock.CAPACITY, List.of()));
        call("continueGame");
        play();
        assertEquals(1, game.coinsCollected());
        gatherToTheFork();
        forkTrip();
        walkTo("forest-brow");
        assertEquals(PRICE, game.coinsCollected(), "the one coin brought in and the five of forest-3");
        assertEquals(LEVEL_COINS, level().finds().coinsFound());
        game.loadNextLevel();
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
        assertTrue(game.artifacts().contains("forest-2", BURROW_CAVE_PAGE), "and it is the burrow cave's page that is held");
        while (level().hasNextRoom()) { takeEverythingHere(); call("enterNextRoom"); }
        takeEverythingHere();
        assertEquals(new com.jlogicsoftware.kimeria.world.LevelFinds(2, 2, 2, 2), salute());
    }
}
