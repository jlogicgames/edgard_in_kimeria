package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.headless.HeadlessFiles;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.jlogicsoftware.kimeria.ArtifactInventory;
import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.GameContext;
import com.jlogicsoftware.kimeria.TrapWarnings;
import com.jlogicsoftware.kimeria.entity.WorldObject;
import com.jlogicsoftware.kimeria.entity.enemy.Bat;
import com.jlogicsoftware.kimeria.entity.enemy.Enemy;
import com.jlogicsoftware.kimeria.entity.items.Collectable;
import com.jlogicsoftware.kimeria.entity.items.ItemType;
import com.jlogicsoftware.kimeria.entity.items.Wall;
import com.jlogicsoftware.kimeria.entity.objects.Escalator;
import com.jlogicsoftware.kimeria.entity.objects.FallingPlatform;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.tiled.TiledObject;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * #763 (D183): the healer's offer to send Edgard back after deaths in the boss fight without the elixir. The schedule is
 * 10 deaths, then 15, 20, 25 and so on counted from each refusal; accepting lifts the fight lock and rebuilds every room's
 * mutable world as authored, keeping the loot already secured and the monsters already killed.
 */
class BossRetryOfferTest {
    /** The rooms of {@code forest-3} by play order (0-based): {@code forest-fork}, whose den holds coins; {@code forest-wolfrun}, the room before the boss, so the pre-boss healer's stop is its exit; the boss. */
    private static final int FORK = 11, LAST_ROOM = 13, BOSS_ROOM = 14;

    private final Assets assets = new Assets() {
        @Override public TextureRegion region(String path, float x, float y, float w, float h) { return new TextureRegion(); }
    };
    private final AtomicInteger coins = new AtomicInteger();
    private final ArtifactInventory artifacts = new ArtifactInventory();
    private final GameContext game = (GameContext) Proxy.newProxyInstance(GameContext.class.getClassLoader(),
        new Class<?>[]{GameContext.class}, (proxy, method, args) -> switch (method.getName()) {
            case "logicalResolution" -> new Vector2(640, 360);
            case "trapWarnings" -> new TrapWarnings();
            case "coinsCollected" -> coins.get();
            case "artifacts" -> artifacts;
            case "spendCoins" -> { coins.addAndGet(-(int) args[0]); yield null; }
            case "addCoin" -> { coins.incrementAndGet(); yield null; }
            default -> method.getReturnType() == boolean.class ? false : null;
        });

    private Player player() { return new Player(assets, game, 0, 0); }

    private Level forest() {
        Gdx.files = new HeadlessFiles();
        com.jlogicsoftware.kimeria.tiled.TiledMapData.load("tiles/forest-3.tmx", assets);
        return new Level(assets, game, player(), "forest-3", Rectangle::new);
    }

    /** Walks on to {@code forest-glade}, the second room, in which the tests below place their own objects. */
    private Level toTheGlade(Level level) {
        while (!level.currentRoomName().equals("forest-glade")) level.enterNextRoom(player());
        return level;
    }

    private void collect(Level level, ItemType... types) {
        var wanted = java.util.Set.of(types);
        new java.util.ArrayList<>(level.objects).stream()
            .filter(Collectable.class::isInstance).map(Collectable.class::cast)
            .filter(c -> wanted.contains(c.type())).forEach(Collectable::collideWithPlayer);
    }

    private static boolean fightCommitted(Level level) throws Exception {
        Field f = Level.class.getDeclaredField("fightCommitted");
        f.setAccessible(true);
        return f.getBoolean(level);
    }

    private static final String DEN = "forest-fork-den";

    private static int currentRoom(Level level) throws Exception {
        Field f = Level.class.getDeclaredField("currentRoom");
        f.setAccessible(true);
        return f.getInt(level);
    }

    @SuppressWarnings("unchecked")
    private static WorldObject roomOwner(Level level, int id) throws Exception {
        Field f = Level.class.getDeclaredField("roomStateOwners");
        f.setAccessible(true);
        return ((Map<Integer, WorldObject>) f.get(level)).get(id);
    }

    private static Enemy<?> bat(Level level) {
        return level.objects.stream().filter(Bat.class::isInstance).map(o -> (Enemy<?>) o).findFirst().orElseThrow();
    }

    private static Enemy<?> otherEnemy(Level level, Enemy<?> not) {
        return level.objects.stream().filter(o -> o instanceof Enemy<?> && o != not).map(o -> (Enemy<?>) o).findFirst().orElseThrow();
    }

    /** Walks the rooms to the one before the boss's, securing each, takes the pre-boss healer's stop and commits to the fight. */
    private void commitAndEnterBossRoom(Level level) throws Exception {
        while (currentRoom(level) < LAST_ROOM) level.enterNextRoom(player());
        level.prepareHealer();
        level.commitBossEncounter();
        level.enterNextRoom(player());
        assertEquals(BOSS_ROOM, currentRoom(level));
        assertNotNull(level.boss());
    }

    /** One death in the boss room, as {@code Player.die} reports it, then the room rebuilt for the retry. */
    private void dieInTheFight(Level level) {
        level.playerDied();
        level.resetCurrentRoom(player());
    }

    @Test void theScheduleIsTenThenFifteenTwentyTwentyFiveFromEachRefusal() {
        BossRetryOffers offers = new BossRetryOffers();
        assertEquals(10, offers.deathsForNextOffer());
        for (int death = 1; death < 10; death++) assertFalse(offers.recordDeath(), "death " + death);
        assertTrue(offers.recordDeath(), "the 10th brings the offer");
        assertTrue(offers.takeDue());
        assertFalse(offers.takeDue(), "an offer is taken once");
        int[] waits = {15, 20, 25, 30, 35, 40};
        for (int wait : waits) {
            offers.refuse();
            assertEquals(wait, offers.deathsForNextOffer());
            for (int death = 1; death < wait; death++) assertFalse(offers.recordDeath(), "death " + death + " of " + wait);
            assertTrue(offers.recordDeath(), "the " + wait + "th death after the refusal");
            assertTrue(offers.takeDue());
        }
    }

    @Test void aRefusalCountsFromTheRefusalNotFromTheStartAndAcceptanceStartsAgainAtTen() {
        BossRetryOffers offers = new BossRetryOffers();
        for (int death = 0; death < 10; death++) offers.recordDeath();
        offers.takeDue();
        offers.refuse();
        assertEquals(0, offers.deaths(), "deaths before the refusal do not count toward the next offer");
        for (int death = 0; death < 14; death++) offers.recordDeath();
        assertFalse(offers.takeDue(), "14 of 15");
        offers.reset();
        assertEquals(0, offers.refusals());
        assertEquals(10, offers.deathsForNextOffer());
        for (int death = 1; death < 10; death++) assertFalse(offers.recordDeath());
        assertTrue(offers.recordDeath());
    }

    @Test void theLevelOffersAfterTheTenthDeathInTheFightThenFifteenMoreAfterARefusal() throws Exception {
        Level level = forest();
        commitAndEnterBossRoom(level);
        for (int death = 1; death < 10; death++) { dieInTheFight(level); assertFalse(level.takeBossRetryOffer(), "death " + death); }
        dieInTheFight(level);
        assertTrue(level.takeBossRetryOffer(), "the 10th death in the fight");
        assertFalse(level.takeBossRetryOffer(), "taken once");
        level.refuseBossRetryOffer();
        for (int death = 1; death < 15; death++) { dieInTheFight(level); assertFalse(level.takeBossRetryOffer(), "refusal + " + death); }
        dieInTheFight(level);
        assertTrue(level.takeBossRetryOffer(), "15 deaths after the refusal");
        level.refuseBossRetryOffer();
        for (int death = 1; death < 20; death++) { dieInTheFight(level); assertFalse(level.takeBossRetryOffer()); }
        dieInTheFight(level);
        assertTrue(level.takeBossRetryOffer(), "then 20");
        level.refuseBossRetryOffer();
        for (int death = 1; death < 25; death++) { dieInTheFight(level); assertFalse(level.takeBossRetryOffer()); }
        dieInTheFight(level);
        assertTrue(level.takeBossRetryOffer(), "then 25");
    }

    @Test void deathsWithTheElixirNeverCountAndNeitherDoDeathsBeforeTheFightIsCommitted() throws Exception {
        Level level = forest();
        for (int death = 0; death < 30; death++) { level.playerDied(); level.resetCurrentRoom(player()); }
        assertEquals(0, level.bossRetryOffers().deaths(), "deaths on the way to the boss are ordinary retries");
        while (currentRoom(level) < LAST_ROOM) level.enterNextRoom(player());
        level.prepareHealer();
        artifacts.drinkBossElixir("forest-3");
        level.commitBossEncounter();
        level.enterNextRoom(player());
        for (int death = 0; death < 40; death++) { dieInTheFight(level); assertFalse(level.takeBossRetryOffer()); }
        assertEquals(0, level.bossRetryOffers().deaths(), "the elixir is drunk: nothing is counted");
    }

    @Test void theElixirBrewedLaterEndsTheCounting() throws Exception {
        Level level = forest();
        commitAndEnterBossRoom(level);
        for (int death = 0; death < 9; death++) dieInTheFight(level);
        assertEquals(9, level.bossRetryOffers().deaths());
        artifacts.drinkBossElixir("forest-3"); // the elixir is in effect: the tenth death does not count
        dieInTheFight(level);
        assertFalse(level.takeBossRetryOffer());
        assertEquals(9, level.bossRetryOffers().deaths());
    }

    @Test void acceptingLiftsTheLockResetsTheCounterAndTheWalkBackReachesTheHealerAgain() throws Exception {
        Level level = forest();
        commitAndEnterBossRoom(level);
        assertTrue(fightCommitted(level));
        for (int death = 0; death < 10; death++) dieInTheFight(level);
        assertTrue(level.takeBossRetryOffer());
        level.refuseBossRetryOffer();
        for (int death = 0; death < 15; death++) dieInTheFight(level);
        assertTrue(level.takeBossRetryOffer());
        level.returnAfterBossRetryOffer(player());
        assertFalse(fightCommitted(level), "the fight lock is lifted");
        assertNull(level.boss(), "the boss room is left");
        assertEquals(0, currentRoom(level));
        assertEquals(new Vector2(8, 256), level.player.position, "the first entrance, like a collection return");
        assertEquals(0, level.bossRetryOffers().deaths());
        assertEquals(0, level.bossRetryOffers().refusals());
        while (currentRoom(level) < LAST_ROOM) level.enterNextRoom(player());
        assertTrue(level.healerAhead(), "the usual pre-boss healer meeting is ahead again");
        level.prepareHealer();
        level.commitBossEncounter();
        level.enterNextRoom(player());
        for (int death = 1; death < 10; death++) { dieInTheFight(level); assertFalse(level.takeBossRetryOffer(), "restarted: death " + death); }
        dieInTheFight(level);
        assertTrue(level.takeBossRetryOffer(), "the schedule restarts from 10");
    }

    @Test void acceptingRejectsAReturnWhenNoFightIsCommitted() {
        Level level = forest();
        assertThrows(IllegalStateException.class, () -> level.returnAfterBossRetryOffer(player()));
    }

    /** A collapsed one-shot platform stays gone until Restart Level on an ordinary return (D26); after the offer is accepted it is as authored again. */
    @Test void acceptingRestoresACollapsedPlatform() throws Exception {
        Level level = toTheGlade(forest());
        TiledObject authored = new TiledObject();
        authored.id = 2010; authored.type = "FallingPlatform"; authored.x = 4064; authored.y = 256; authored.width = 32; authored.height = 16;
        level.map.layer("SpawnPoints").add(authored);
        level.resetCurrentRoom(player());
        var platform = (FallingPlatform) roomOwner(level, 2010);
        platform.collideWithActor(); platform.update(8f); platform.update(2f);
        assertTrue(platform.isRemoved(), "the one-shot platform is spent");
        while (currentRoom(level) < LAST_ROOM) level.enterNextRoom(player());
        level.prepareHealer();
        level.returnForCollection(player()); toTheGlade(level); // an ordinary return keeps it as played (D26)
        assertTrue(roomOwner(level, 2010).isRemoved(), "a collection return keeps the collapsed platform");
        commitAndEnterBossRoom(level);
        for (int death = 0; death < 10; death++) dieInTheFight(level);
        assertTrue(level.takeBossRetryOffer());
        level.returnAfterBossRetryOffer(player()); toTheGlade(level);
        var restored = (FallingPlatform) roomOwner(level, 2010);
        assertNotSame(platform, restored);
        assertFalse(restored.isRemoved());
        assertFalse(restored.isFalling());
        assertTrue(level.fallingPlatforms.contains(restored), "back among the live platforms");
    }

    /**
     * Platforms, a lever with its door and lift, surviving monsters: all as authored. Secured coins, an ingredient and a
     * killed monster stay secured, and a coin or ingredient is never paid twice.
     */
    @Test void acceptingRebuildsMutableWorldAsAuthoredButKeepsSecuredLootAndKilledMonsters() throws Exception {
        Level level = toTheGlade(forest());
        // A chain of mutable owners beside the shipped route, as the room-state tests build it (ids 2000 to 2003).
        TiledObject falling = new TiledObject();
        falling.id = 2000; falling.type = "FallingPlatform"; falling.x = 4064; falling.y = 256; falling.width = 32; falling.height = 16;
        level.map.layer("SpawnPoints").add(falling);
        TiledObject trigger = new TiledObject();
        trigger.id = 2001; trigger.type = "Trigger"; trigger.name = "approach"; trigger.x = 3744; trigger.y = 288; trigger.width = 32; trigger.height = 32;
        level.map.layer("SpawnPoints").add(trigger);
        TiledObject door = new TiledObject();
        door.id = 2002; door.type = "Actionable"; door.name = "approach"; door.x = 4064; door.y = 272; door.width = 32; door.height = 48;
        door.properties.put("type", "Wall");
        level.map.layer("SpawnPoints").add(door);
        TiledObject lift = new TiledObject();
        lift.id = 2003; lift.type = "Escalator"; lift.name = "approach"; lift.x = 4088; lift.y = 272; lift.width = 32; lift.height = 16;
        lift.properties.put("offPos", "2");
        level.map.layer("SpawnPoints").add(lift);
        TiledObject survivor = new TiledObject(); // beside the room's own wolf, which dies
        survivor.id = 2020; survivor.type = "Bat"; survivor.x = 4100; survivor.y = 160; survivor.width = 16; survivor.height = 16;
        survivor.properties.put("isVertical", "true"); survivor.properties.put("offNeg", "1"); survivor.properties.put("offPos", "1");
        level.map.layer("SpawnPoints").add(survivor);
        level.resetCurrentRoom(player());
        float authoredBatX = bat(level).getX();
        Enemy<?> surviving = bat(level), killed = otherEnemy(level, surviving);

        killed.collidedWithActor(true);
        surviving.position.x += 8;
        var spentPlatform = level.fallingPlatforms.get(0);
        spentPlatform.collideWithActor(); spentPlatform.update(8f); spentPlatform.update(2f);
        assertTrue(spentPlatform.isRemoved());
        level.activateTrigger(level.triggers.stream().filter(t -> t.targetId.equals("approach")).findFirst().orElseThrow());
        assertTrue(roomOwner(level, 2002).isRemoved(), "the door is open");
        var movedLift = level.escalators.get(0);
        assertEquals(Escalator.State.IDLE, movedLift.getState(), "the lever stopped the lift");
        while (!level.currentRoomName().equals("forest-ridge")) level.enterNextRoom(player());
        collect(level, ItemType.BAT);
        while (currentRoom(level) < FORK) level.enterNextRoom(player());
        takeDenCoins(level); // the linear rooms hold none (#947)
        commitAndEnterBossRoom(level);
        assertTrue(artifacts.hasIngredient(ItemType.BAT), "secured on the way");
        int coinsKept = coins.get(), securedCoins = level.forestCoinsSecured();
        assertTrue(securedCoins > 0);
        for (int death = 0; death < 10; death++) dieInTheFight(level);
        assertTrue(level.takeBossRetryOffer());

        level.returnAfterBossRetryOffer(player()); toTheGlade(level);

        assertEquals(coinsKept, coins.get(), "no coin is taken back or paid twice");
        assertTrue(artifacts.hasIngredient(ItemType.BAT), "the secured ingredient stays in the inventory");
        assertFalse(level.objects.contains(killed), "the killed monster stays killed");
        assertEquals(1, level.objects.stream().filter(Enemy.class::isInstance).count(), "only the one that was never killed is back");
        Enemy<?> back = bat(level);
        assertNotSame(surviving, back);
        assertEquals(authoredBatX, back.getX(), "the survivor is where the map puts it, not where it was left");
        var platform = (FallingPlatform) roomOwner(level, 2000);
        assertFalse(platform.isRemoved());
        assertFalse(platform.isFalling());
        assertEquals(256, platform.getY());
        var wall = level.objects.stream().filter(Wall.class::isInstance).map(Wall.class::cast).findFirst().orElseThrow();
        assertTrue(wall.isActive(), "the door is shut again");
        assertFalse(wall.isRemoved());
        assertTrue(level.collisionBlocks.contains(wall));
        assertEquals(Escalator.State.RUN, level.escalators.get(0).getState(), "the lift runs as authored");
        level.enterNextRoom(player());
        assertTrue(level.objects.stream().noneMatch(o -> o instanceof Collectable c && c.type() == ItemType.BAT),
            "the secured Bat is not over the ledge again");
        assertEquals(securedCoins, level.forestCoinsSecured(), "collected identities stay collected");
        while (currentRoom(level) < FORK) level.enterNextRoom(player());
        enterDen(level);
        assertEquals(List.of(), level.objects.stream().filter(o -> o instanceof Collectable c && c.type() == ItemType.COIN).toList(), "the secured coin stays collected");
    }

    private void takeDenCoins(Level level) {
        enterDen(level);
        collect(level, ItemType.COIN);
        stand(level, level.roomLayout.rooms.get(level.roomLayout.decoyNamed(DEN).sideRoom()).exit());
        level.beginLeaving();
        level.enterNextRoom(player());
    }

    private void enterDen(Level level) {
        stand(level, level.roomLayout.decoyNamed(DEN).rect());
        assertTrue(level.atDecoy());
        level.beginLeaving();
        level.enterNextRoom(player());
        assertTrue(level.inSideRoom());
    }

    private static void stand(Level level, Rectangle r) {
        level.player.position.set(r.x + r.width / 2 - Player.BODY_OFFSET_X - Player.BODY_WIDTH / 2f, r.y + r.height / 2 - Player.BODY_OFFSET_Y - Player.BODY_HEIGHT / 2f);
    }
}
