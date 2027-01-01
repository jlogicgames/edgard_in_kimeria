package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Files;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.headless.HeadlessFiles;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.jlogicsoftware.kimeria.testsupport.FixtureFiles;
import com.jlogicsoftware.kimeria.testsupport.LevelMaps;
import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.ArtifactInventory;
import com.jlogicsoftware.kimeria.GameContext;
import com.jlogicsoftware.kimeria.TrapWarnings;
import com.jlogicsoftware.kimeria.effects.Torch;
import com.jlogicsoftware.kimeria.entity.Entity;
import com.jlogicsoftware.kimeria.effects.PickupSparksFx;
import com.jlogicsoftware.kimeria.entity.items.Collectable;
import com.jlogicsoftware.kimeria.entity.items.ItemType;
import com.jlogicsoftware.kimeria.entity.items.Bomb;
import com.jlogicsoftware.kimeria.effects.BombExplosionEffect;
import com.jlogicsoftware.kimeria.entity.environment.Checkpoint;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.RoomEdge;
import com.jlogicsoftware.kimeria.tiled.TiledMapData;
import com.jlogicsoftware.kimeria.tiled.TiledObject;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.jupiter.api.Assertions.*;
import com.jlogicsoftware.kimeria.testsupport.RoomEdge;

class RoomTest {
    private final Files previousFiles = Gdx.files;

    @AfterEach void restoreFiles() { Gdx.files = previousFiles; }

    private static final float EAVES_X = RoomEdge.x("forest-4", "forest-eaves");
    private static final float HUSH_X = RoomEdge.x("forest-4", "forest-hush");
    private final Assets assets = new Assets() {
        @Override public TextureRegion region(String path, float x, float y, float w, float h) {
            return new TextureRegion();
        }
    };
    private final AtomicInteger coins = new AtomicInteger();
    private final ArtifactInventory artifacts = new ArtifactInventory();
    private final java.util.List<String> sounds = new java.util.ArrayList<>();
    private int fanfares;
    private final GameContext game = (GameContext) Proxy.newProxyInstance(GameContext.class.getClassLoader(),
        new Class<?>[]{GameContext.class}, (proxy, method, args) -> switch (method.getName()) {
            case "logicalResolution" -> new Vector2(640, 360);
            case "trapWarnings" -> new TrapWarnings();
            case "coinsCollected" -> coins.get();
            case "artifacts" -> artifacts;
            case "spendCoins" -> { coins.addAndGet(-(int) args[0]); yield null; }
            case "addCoin" -> { coins.incrementAndGet(); yield null; }
            case "playSounds" -> true;
            case "playSound" -> { sounds.add((String) args[0]); yield null; }
            case "playFanfare" -> { fanfares++; yield null; }
            default -> method.getReturnType() == boolean.class ? false : null;
        });

    private TiledMapData map(String name) {
        Gdx.files = new FixtureFiles(new HeadlessFiles());
        return TiledMapData.load("tiles/" + name + ".tmx", assets);
    }
    private Player player() { return new Player(assets, game, 0, 0); }
    /** forest-3 as entered, in its first room (#954). */
    private Level forestThreeStart() { Gdx.files = new FixtureFiles(new HeadlessFiles()); return new Level(assets, game, player(), "forest-3", Rectangle::new); }
    /** forest-3 in {@code forest-glade}, the second room: most of these tests work in it. */
    private Level forestThree() { Level level = forestThreeStart(); to(level, "forest-glade"); return level; }
    /** Through the rooms to {@code room}, securing each on the way; no step when the hero is in it. */
    private void to(Level level, String room) { while (!level.currentRoomName().equals(room)) level.enterNextRoom(player()); }
    /** forest-4 as entered, in its first room: the healer, the two ingredients and the boss (D243). */
    private Level forestFour() { Gdx.files = new FixtureFiles(new HeadlessFiles()); return new Level(assets, game, player(), "forest-4", Rectangle::new); }
    /** Through the rooms to the one before the boss, where the healer stands; returns how many rooms the hero has been in, the first one too. */
    private int toTheHealer(Level level) { int walked = 1; while (!level.healerAhead()) { level.enterNextRoom(player()); walked++; } return walked; }
    /** forest-4's ingredient rooms: the Mushroom on a high ledge of the roots, the Bat on one of the gorge. */
    private static final String MUSHROOM_ROOM = "forest-roots", BAT_ROOM = "forest-gorge";
    /** The level keeps the pickup with that object id. */
    private static boolean keeps(Level level, int id) { return level.keptPickups().stream().anyMatch(at -> at.id() == id); }
    private Level forest() { Gdx.files = new FixtureFiles(new HeadlessFiles()); return new Level(assets, game, player(), "forest-2", Rectangle::new); }
    /**
     * Test resource {@code tiles/practice-test.level}: forest-2's D24 practice stone, carryable torch and lever-lit torch
     * (ids 116, 117, 119, same positions) in a first room, then a hall and a boss room so the healer return works. The
     * shipped map dropped them in #376.
     */
    /** Test resource {@code tiles/bomb-rooms-test.level}: the Bomb (id 54) and a coin in a first room, then a hall and a boss room; the Bomb left the forest for the Fortress (D128). */
    private Level bombRooms() { Gdx.files = new FixtureFiles(new HeadlessFiles()); return new Level(assets, game, player(), "bomb-rooms-test", Rectangle::new); }
    private Level practice() { Gdx.files = new FixtureFiles(new HeadlessFiles()); return new Level(assets, game, player(), "practice-test", Rectangle::new); }

    private com.jlogicsoftware.kimeria.entity.items.FireballRefill refill(Level level) {
        return level.objects.stream().filter(com.jlogicsoftware.kimeria.entity.items.FireballRefill.class::isInstance)
            .map(com.jlogicsoftware.kimeria.entity.items.FireballRefill.class::cast).findFirst().orElseThrow();
    }

    private static com.jlogicsoftware.kimeria.tiled.TiledObject refillAt(Level level) {
        var refill = new com.jlogicsoftware.kimeria.tiled.TiledObject(); // forest-4 authors none: one of the level's own kind, in its second room
        refill.id = 2030; refill.type = "FireballRefill"; refill.name = "Fireball"; refill.x = EAVES_X + 440; refill.y = 204; // added after load: the layer offset is already in it refill.width = 16; refill.height = 16;
        level.roomMaps().stream().filter(m -> m.room.id().equals("forest-eaves")).findFirst().orElseThrow().map.layer("SpawnPoints").add(refill);
        return refill;
    }

    @Test void fireballRefillsRollbackOnDeathAndStayConsumedOnSecuredCollectionReturns() {
        Level level = forestFour();
        refillAt(level);
        level.rangedStock.restore(1);
        to(level, "forest-eaves");
        var first = refill(level);
        assertEquals(EAVES_X + 440, first.getX());
        assertEquals(204, first.getY(), "placed where its object says");
        first.collideWithPlayer(); first.collideWithPlayer();
        assertEquals(2, level.rangedStock.count(), "One authored refill grants exactly one charge");
        assertTrue(artifacts.items().isEmpty(), "Ammunition is not a recipe ingredient");
        level.resetCurrentRoom(player());
        assertEquals(1, level.rangedStock.count());
        assertFalse(refill(level).isRemoved());
        assertFalse(keeps(level, 2030));
        refill(level).collideWithPlayer();
        toTheHealer(level); // the room before the boss, where the healer stands
        level.prepareHealer();
        assertTrue(keeps(level, 2030));
        for (int visit = 0; visit < 3; visit++) {
            level.returnForCollection(player()); to(level, "forest-eaves"); // the way back (#959) is the first room: no coin or ingredient is held
            assertTrue(level.objects.stream().noneMatch(com.jlogicsoftware.kimeria.entity.items.FireballRefill.class::isInstance));
            assertEquals(2, level.rangedStock.count(), "Secured refill cannot be farmed");
            toTheHealer(level); // the healer's room, so the next return is open
        }
        to(level, "forest-boss");
        level.rangedStock.spend();
        level.resetCurrentRoom(player());
        assertEquals(2, level.rangedStock.count(), "Boss death restores its entry stock");
        var stock = level.rangedStock;
        stock.restartLevel();
        Level restarted = new Level(assets, game, player(), "forest-4", Rectangle::new, stock);
        refillAt(restarted);
        to(restarted, "forest-eaves");
        assertFalse(refill(restarted).isRemoved(), "Restart rebuilds the authored opportunity");
        assertEquals(3, stock.count(), "Restart restores level-entry stock, not collected charges");
    }

    @Test void cameraShakeNeverPullsAnInspectionViewBackIntoTheRoom() {
        Level level = forest();
        for (float y : new float[]{-400, 408}) {
            Rectangle view = new Rectangle(0, y, 640, 360);
            assertEquals(new Vector2(), level.cameraShakeOffset(view));
            level.shakeAfterBossAttack();
            Vector2 shake = level.cameraShakeOffset(view);
            assertEquals(0, shake.y, .001, "Only shake is bounded; the inspection offset is retained");
            assertTrue(Math.abs(shake.x) <= 1.25f);
            level.clearCameraEffects();
        }
    }

    /** The three rooms of the fixture as their maps, for a test to change in memory. */
    private List<TiledMapData> bombMaps() {
        List<TiledMapData> maps = new java.util.ArrayList<>();
        for (String room : List.of("bombs", "hall", "boss")) maps.add(map("bomb-rooms-test/" + room));
        return maps;
    }
    private static TiledObject marker(TiledMapData map, String type) { return map.layer("Rooms").stream().filter(o -> type.equals(o.type)).findFirst().orElseThrow(); }
    private static String refusal(List<TiledMapData> maps) {
        return assertThrows(IllegalArgumentException.class, () -> new RoomLayout(maps, List.of(), List.of("first", "second", "third"))).getMessage();
    }
    /** There is no room without its marker: a map says itself how large its room is and where it starts. */
    @Test void aMapWithoutARoomMarkerFailsAtLoad() {
        List<TiledMapData> maps = bombMaps();
        maps.get(1).objectGroups.get("Rooms").clear();
        assertEquals("second: tiles/bomb-rooms-test/hall.tmx: A map needs one Room marker, it holds none", refusal(maps));
    }
    /**
     * forest-1 (D67, #104, #349, #375, #418, #363, #484): the first-RedMob room comes first in play order (it lies after the tree room on the map; the
     * Rooms list, not x, sets the order) and holds the Player spawn as its entrance; the deadfall room (D88), the trap course, the lever lesson room (D86),
     * the spider's first room, the bramble room, the spider's climbing room, the route room, the guard room, the hive room and the tree room follow, and the
     * tree room is last and holds the Checkpoint at its top.
     */
    @Test void forestOneRunsFromTheMobRoomToTheTreeRoomWithTheCheckpointInPlayOrder() {
        LevelPlan plan = plan("forest-1");
        RoomLayout layout = plan.layout;
        List<String> order = List.of("forest-1-mob", "forest-1-deadfall", "forest-1-escalators", "forest-1-traps", "forest-1-lever", "forest-1-spider", "forest-1-bramble",
            "forest-1-climb", "forest-1-route", "forest-1-guard", "forest-1-hive", "forest-1-tree");
        assertEquals(order.size(), layout.linearCount);
        for (int i = 0; i < order.size(); i++) {
            assertEquals(order.get(i), layout.rooms.get(i).id(), "room " + i);
            if (i < order.size() - 1) assertNotNull(layout.rooms.get(i).exit(), order.get(i) + " leads on to " + order.get(i + 1));
        }
        assertEquals(order.size() + 3, layout.rooms.size(), "three side rooms after the linear ones, the guard room's cave (#960, D205), the hive room's and the tree room's (#1008)");
        assertEquals("forest-1-guard-cave", layout.rooms.get(order.size()).id());
        assertEquals("forest-1-hive-cave", layout.rooms.get(order.size() + 1).id());
        assertEquals("forest-1-tree-cave", layout.rooms.get(order.size() + 2).id());
        var spawn = plan.rooms.get(0).layer("SpawnPoints").stream().filter(o -> "Player".equals(o.type)).findFirst().orElseThrow();
        assertEquals(new Vector2(spawn.x, spawn.y), layout.rooms.get(0).entrance());
        int last = order.size() - 1;
        assertNull(layout.rooms.get(last).exit());
        assertEquals(List.of(last), roomsWith("forest-1", "Checkpoint"));
    }
    /** Fourteen linear rooms (D243: the wolf rooms and the boss moved to forest-3; #952: seven new ones); the verge is last, its Checkpoint the level's only one; then the two side rooms of the decoys (D205, #960), kept out of the linear list. */
    @Test void forestTwoRunsFromTheEntryToTheVergeWithTheCheckpointInPlayOrder() {
        RoomLayout layout = layout("forest-2", 14, "forest-entry", "forest-walls", "forest-fissure", "forest-scree", "forest-roost", "forest-ditch", "forest-hollow", "forest-weir", "forest-canopy", "forest-sieve", "forest-burrow", "forest-gate", "forest-swing", "forest-verge", "forest-weir-den", "forest-burrow-cave", "forest-verge-den");
        var spawns = LevelMaps.objects(plan("forest-2"), "SpawnPoints");
        assertEquals(List.of(13), roomsWith("forest-2", "Checkpoint"));
        assertTrue(spawns.stream().noneMatch(o -> "Boss".equals(o.type)));
    }
    /** The wolf rooms and the new rooms of #954, the boss last (D243), and the two side rooms of the decoys (D205), kept out of the linear list. */
    @Test void forestThreeRunsFromTheNestToTheBrowWithSixSideRooms() {
        RoomLayout layout = layout("forest-3", 16, "forest-nest", "forest-glade", "forest-perch", "forest-burr", "forest-ridge", "forest-quill", "forest-tumble", "forest-copse", "forest-ruts", "forest-cones", "forest-teeth", "forest-fork", "forest-chimes", "forest-wolfrun", "forest-thicket", "forest-brow", "forest-tumble-cave", "forest-copse-den", "forest-ruts-cave", "forest-teeth-den", "forest-fork-den", "forest-thicket-cave"); // forest-teeth-den: a wolf den (#995)
        assertEquals(List.of(), roomsWith("forest-3", "Boss"), "the boss moved to forest-4");
        assertEquals(List.of(15), roomsWith("forest-3", "Checkpoint"), "the brow ends the level");
    }
    /** The new rooms before the boss, the boss last (D243); the healer stands before it. More rooms go in before the boss. */
    @Test void forestFourRunsFromTheHushToTheBossWithSevenCaves() {
        RoomLayout layout = layout("forest-4", 19, /* forest-midges-den is the second wolf den (#995) */ "forest-hush", "forest-eaves", "forest-noose", "forest-pebble", "forest-roots", "forest-gorge", "forest-midges", "forest-warren", "forest-pack", "forest-logs",
            "forest-hook", "forest-combs", "forest-scar", "forest-spines", "forest-wake", "forest-pale", "forest-watch", "forest-flight", "forest-boss",
            "forest-noose-den", "forest-roots-cave", "forest-midges-den", "forest-logs-den", "forest-combs-cave", "forest-scar-den", "forest-pale-cave");
        assertEquals(List.of(), roomsWith("forest-4", "Checkpoint"), "the boss ends the level");
        assertEquals(List.of(layout.linearCount - 1), roomsWith("forest-4", "Boss"));
    }
    private LevelPlan plan(String level) {
        Gdx.files = new FixtureFiles(new HeadlessFiles());
        return LevelPlan.load(assets, level);
    }
    /** The index of the room of every object of {@code type} in the level. */
    private List<Integer> roomsWith(String level, String type) {
        List<Integer> found = new java.util.ArrayList<>();
        var rooms = plan(level).rooms;
        for (int i = 0; i < rooms.size(); i++) for (var o : rooms.get(i).layer("SpawnPoints")) if (type.equals(o.type)) found.add(i);
        return found;
    }
    /** {@code name} holds exactly {@code rooms}, the first {@code linear} of them in play order, the caves in the order of the rooms that lead to them; all but the last of those lead on, and so does every side room. */
    private RoomLayout layout(String name, int linear, String... rooms) {
        LevelPlan plan = plan(name);
        RoomLayout layout = plan.layout;
        assertEquals(List.of(rooms), LevelMaps.order(layout).stream().map(i -> layout.rooms.get(i).id()).toList());
        assertEquals(linear, layout.linearCount);
        LevelMaps.objects(plan, "SpawnPoints"); // refuses an object in no room
        LevelMaps.objects(plan, "Collisions");
        for (int i = 0; i < rooms.length; i++) assertEquals(i == linear - 1, layout.rooms.get(i).exit() == null, rooms[i]);
        return layout;
    }
    /** #773: the healer's witch and fire pieces open on entering the rooms whose {@code Room} object carries {@code tale}; no other room does. */
    @Test void onlyTheFirstDenRoomOfForestThreeNamesTheDenTale() {
        RoomLayout layout = plan("forest-3").layout;
        for (RoomLayout.Room room : layout.rooms)
            assertEquals(room.id().equals("forest-teeth") ? RoomLayout.TALE_DEN : room.id().equals("forest-wolfrun") ? RoomLayout.TALE_CHAPTER : "", room.tale(), room.id());
        assertTrue(layout.rooms.stream().map(RoomLayout.Room::id).toList().indexOf("forest-teeth") > 0, "never the first room of a level");
    }

    /** #994: the healer's word of the tablet opens on entering the room before the guardian's, which holds his door; the guardian's room names none. */
    @Test void onlyForestFlightNamesTheTabletTale() {
        RoomLayout layout = plan("forest-4").layout;
        for (RoomLayout.Room room : layout.rooms)
            assertEquals(room.id().equals("forest-flight") ? RoomLayout.TALE_TABLET : "", room.tale(), room.id());
        List<String> ids = layout.rooms.stream().map(RoomLayout.Room::id).toList();
        assertEquals(ids.indexOf("forest-boss") - 1, ids.indexOf("forest-flight"), "the room before the guardian's");
    }

    @Test void onlyTheTrapCourseAndTheRouteRoomOfForestOneNameATale() {
        RoomLayout layout = plan("forest-1").layout;
        for (RoomLayout.Room room : layout.rooms) {
            String expected = room.id().equals("forest-1-tree") ? RoomLayout.TALE_CHAPTER : room.id().equals("forest-1-traps") ? RoomLayout.TALE_WITCH : room.id().equals("forest-1-route") ? RoomLayout.TALE_FIRE : "";
            assertEquals(expected, room.tale(), room.id());
        }
        assertEquals(3, layout.rooms.stream().map(RoomLayout.Room::id).toList().indexOf("forest-1-traps"), "room 4 of 12 (0-based 3)");
        assertEquals(8, layout.rooms.stream().map(RoomLayout.Room::id).toList().indexOf("forest-1-route"), "room 9 of 12 (0-based 8)");
        for (String level : List.of("forest-0", "forest-2", "forest-3", "forest-4")) for (RoomLayout.Room room : plan(level).layout.rooms)
            assertEquals(level.equals("forest-2") && room.id().equals("forest-swing") || level.equals("forest-3") && room.id().equals("forest-wolfrun") ? RoomLayout.TALE_CHAPTER
                : level.equals("forest-3") && room.id().equals("forest-teeth") ? RoomLayout.TALE_DEN : level.equals("forest-4") && room.id().equals("forest-flight") ? RoomLayout.TALE_TABLET : "", room.tale(),
                level + " " + room.id() + ": only forest-1 tells in rooms, but the chapter of each level (D318), the healer's word of the dens (#995) in forest-teeth and of the tablet (#994) in forest-flight");
    }
    @Test void anUnknownTaleNameFailsAtLoad() {
        List<TiledMapData> maps = bombMaps();
        marker(maps.get(1), "Room").properties.put("tale", "dragon");
        assertTrue(refusal(maps).contains("Unknown tale 'dragon'"));
    }
    /** D318: only a level with a chapter may have a room that tells one; forest-9 is no such level. */
    @Test void aChapterRoomInALevelWithoutAChapterFailsAtLoad() {
        Gdx.files = new FixtureFiles(new HeadlessFiles());
        String message = assertThrows(IllegalArgumentException.class, () -> LevelPlan.load(assets, "forest-9")).getMessage();
        assertTrue(message.contains("tells a chapter"), message);
    }
    @Test void aTaleOnTheFirstRoomOrOnTwoRoomsFailsAtLoad() {
        List<TiledMapData> first = bombMaps();
        marker(first.get(0), "Room").properties.put("tale", "witch");
        assertTrue(refusal(first).contains("The first room cannot open on a tale"), "room 0 plays no entry piece: the fairy starts it");
        List<TiledMapData> twice = bombMaps();
        for (int i = 1; i < twice.size(); i++) marker(twice.get(i), "Room").properties.put("tale", "witch");
        assertTrue(refusal(twice).contains("is on two rooms"), "one tale, one room");
    }
    @Test void malformedRoomsFailInsteadOfSilentlyBecomingWholeLevel() {
        for (String type : List.of("RoomStart", "RoomExit")) {
            List<TiledMapData> missing = bombMaps();
            missing.get(1).objectGroups.get("Rooms").removeIf(o -> type.equals(o.type));
            assertTrue(refusal(missing).contains("Expected one " + type + " for hall"));
        }
        List<TiledMapData> outside = bombMaps();
        marker(outside.get(1), "RoomExit").x = -100;
        assertTrue(refusal(outside).contains("Entrance/exit outside room: hall"));
        List<TiledMapData> large = bombMaps();
        marker(large.get(1), "Room").width += 16;
        assertTrue(refusal(large).contains("Invalid room bounds: hall"));
        List<TiledMapData> two = bombMaps();
        two.get(1).objectGroups.get("Rooms").add(marker(two.get(2), "Room"));
        assertTrue(refusal(two).contains("A map needs one Room marker and no other, it holds the Room boss"));
    }
    @Test void deathRestoresActiveObjectsAndDiscardsUnkeptPickupsAndEffects() {
        Level level = bombRooms();
        Collectable coin = level.objects.stream().filter(Collectable.class::isInstance).map(Collectable.class::cast).findFirst().orElseThrow();
        coin.collideWithPlayer();
        Bomb bomb = level.objects.stream().filter(Bomb.class::isInstance).map(Bomb.class::cast).findFirst().orElseThrow();
        bomb.removeFromParent();
        level.resetCurrentRoom(player());
        assertFalse(level.objects.contains(coin));
        assertFalse(level.objects.contains(bomb));
        assertTrue(level.objects.stream().anyMatch(o -> o instanceof Bomb && !o.isRemoved()));
        assertTrue(level.keptPickups().isEmpty());
        level.keepPickups();
        assertTrue(level.keptPickups().isEmpty());
        int count = level.objects.size();
        for (int i = 0; i < 4; i++) level.resetCurrentRoom(player());
        assertEquals(count, level.objects.size());
        assertEquals(new Vector2(64, 272), level.player.position);
    }
    @Test void bombDamagesThePlayerOnlyAtDetonationAndRetryDiscardsItsPendingEffect() {
        Level level = bombRooms();
        Bomb bomb = level.objects.stream().filter(Bomb.class::isInstance).map(Bomb.class::cast).findFirst().orElseThrow();
        Rectangle playerBounds = level.player.hitboxBounds();
        level.player.position.add(bomb.centerX() - playerBounds.x, bomb.centerY() - playerBounds.y);
        bomb.collideWithPlayer();
        bomb.update(TrapWarnings.DEFAULT_WARNING_SECONDS * 0.6f);
        assertFalse(level.player.isGotHit());
        bomb.update(TrapWarnings.DEFAULT_WARNING_SECONDS * 0.41f);
        assertTrue(level.player.isGotHit());
        level.resetCurrentRoom(player()); // Effect is still queued, not yet in objects.
        level.update(0f);
        assertFalse(level.objects.stream().anyMatch(BombExplosionEffect.class::isInstance));
        Bomb restored = level.objects.stream().filter(Bomb.class::isInstance).map(Bomb.class::cast).findFirst().orElseThrow();
        restored.update(10f);
        assertFalse(restored.isRemoved());
        restored.collideWithPlayer();
        restored.update(TrapWarnings.DEFAULT_WARNING_SECONDS * 0.6f);
        assertFalse(restored.isRemoved());
        restored.update(TrapWarnings.DEFAULT_WARNING_SECONDS * 0.41f);
        assertTrue(restored.isRemoved());
        assertFalse(level.player.isGotHit(), "The respawned player is outside the blast");
        level.update(0f);
        assertTrue(level.objects.stream().anyMatch(BombExplosionEffect.class::isInstance));
        level.resetCurrentRoom(player()); // Also discard an effect already added to objects.
        assertFalse(level.objects.stream().anyMatch(BombExplosionEffect.class::isInstance));
    }
    @Test void nextRoomKeepsPassedStateAndOnlyResetsItsOwnPickups() {
        Level level = forest();
        Entity enemy = level.objects.stream().filter(com.jlogicsoftware.kimeria.entity.enemy.Enemy.class::isInstance)
            .map(Entity.class::cast).findFirst().orElseThrow();
        enemy.removeFromParent();
        level.enterNextRoom(player());
        assertTrue(enemy.isRemoved());
        assertFalse(level.objects.contains(enemy));
        assertEquals(new Vector2(RoomEdge.x("forest-2", "forest-walls") + 16, 256), level.player.position, "forest-walls entrance (#376)");
        level.enterNextRoom(player());
        Collectable page = level.objects.stream().filter(Collectable.class::isInstance).map(Collectable.class::cast).findFirst().orElseThrow();
        page.collideWithPlayer();
        level.enterNextRoom(player());
        assertEquals(1, level.keptPickups().size());
        assertTrue(page.isCollected());
        assertEquals(new Vector2(RoomEdge.x("forest-2", "forest-scree") + 8, 256), level.player.position, "forest-scree entrance (#952)");
        level.enterNextRoom(player());
        assertEquals(new Vector2(RoomEdge.x("forest-2", "forest-roost") + 8, 256), level.player.position, "forest-roost entrance (#330)");
        level.enterNextRoom(player());
        assertEquals(new Vector2(RoomEdge.x("forest-2", "forest-ditch") + 8, 256), level.player.position, "forest-ditch entrance (#952)");
        level.enterNextRoom(player());
        assertEquals(new Vector2(RoomEdge.x("forest-2", "forest-hollow") + 32, 256), level.player.position, "forest-hollow entrance (#645)");
        level.enterNextRoom(player());
        assertEquals(new Vector2(RoomEdge.x("forest-2", "forest-weir") + 8, 256), level.player.position, "forest-weir entrance (#952)");
        level.enterNextRoom(player());
        assertEquals(new Vector2(RoomEdge.x("forest-2", "forest-canopy") + 16, 256), level.player.position, "forest-canopy entrance");
        var secondCoin = level.objects.stream().filter(Collectable.class::isInstance).map(Collectable.class::cast).findFirst().orElseThrow();
        secondCoin.collideWithPlayer();
        level.resetCurrentRoom(player());
        assertEquals(1, level.keptPickups().size());
        assertFalse(level.objects.stream().anyMatch(Checkpoint.class::isInstance));
        assertTrue(enemy.isRemoved());
        level.enterNextRoom(player());
        assertEquals(new Vector2(RoomEdge.x("forest-2", "forest-sieve") + 8, 208), level.player.position, "forest-sieve entrance (#952)");
        level.enterNextRoom(player());
        assertEquals(new Vector2(RoomEdge.x("forest-2", "forest-burrow") + 8, 256), level.player.position, "forest-burrow entrance (#952)");
        level.enterNextRoom(player());
        assertEquals(new Vector2(RoomEdge.x("forest-2", "forest-gate") + 32, 256), level.player.position, "forest-gate entrance (#852)");
        level.enterNextRoom(player());
        assertEquals(new Vector2(RoomEdge.x("forest-2", "forest-swing") + 8, 208), level.player.position, "forest-swing entrance (#952)");
        level.enterNextRoom(player());
        assertEquals(new Vector2(RoomEdge.x("forest-2", "forest-verge") + 8, 256), level.player.position, "forest-verge entrance (#952)");
        level = forestThreeStart();
        assertEquals(new Vector2(8, 256), level.player.position, "forest-nest entrance (#954)");
        level.enterNextRoom(player());
        assertEquals(new Vector2(RoomEdge.x("forest-3", "forest-glade"), 256), level.player.position, "forest-glade entrance (#331)");
        level.enterNextRoom(player());
        assertEquals(new Vector2(RoomEdge.x("forest-3", "forest-perch") + 8, 256), level.player.position, "forest-perch entrance (#954)");
        level.enterNextRoom(player());
        assertEquals(new Vector2(RoomEdge.x("forest-3", "forest-burr") + 8, 256), level.player.position, "forest-burr entrance (#954)");
        level.enterNextRoom(player());
        assertEquals(new Vector2(RoomEdge.x("forest-3", "forest-ridge") + 8, 256), level.player.position, "forest-ridge entrance (#525; 7 px left since #719; 1 px more for #975, so that the hero box clears the first log)");
        level.enterNextRoom(player());
        assertEquals(new Vector2(RoomEdge.x("forest-3", "forest-quill") + 8, 256), level.player.position, "forest-quill entrance (#954)");
        level.enterNextRoom(player());
        assertEquals(new Vector2(RoomEdge.x("forest-3", "forest-tumble") + 8, 176), level.player.position, "forest-tumble entrance (#954)");
        level.enterNextRoom(player());
        assertEquals(new Vector2(RoomEdge.x("forest-3", "forest-copse") + 24, 256), level.player.position, "forest-copse entrance (#855)");
        level = forestFour();
        assertEquals(new Vector2(HUSH_X + 8, 256), level.player.position, "forest-hush entrance");
        level.player.debugTriggerCheckpoint();
        assertEquals(Player.State.IDLE, level.player.getState(), "Debug checkpoint cannot bypass boss");
    }
    @Test void hotReloadInSecondRoomKeepsPositionAndCorrectRespawnEntrance() {
        Level level = forest();
        float canopy = RoomEdge.x("forest-2", "forest-canopy");
        level.reloadAt("forest-canopy", new Vector2(canopy + 220, 256));
        assertEquals(new Vector2(canopy + 220, 256), level.player.position);
        assertEquals(canopy, level.ground.bounds().x);
        level.resetCurrentRoom(player());
        assertEquals(new Vector2(canopy + 16, 256), level.player.position);
        assertEquals(Player.State.IDLE, level.player.getState());
        assertEquals(canopy, level.player.roomCameraTarget().x);
    }

    private Collectable artifact(Level level, ItemType type) {
        return level.objects.stream().filter(Collectable.class::isInstance).map(Collectable.class::cast)
            .filter(item -> item.type() == type).findFirst().orElseThrow();
    }

    /** The F3 debug hotkey's ripple is the one user of {@code RippleEffect} now: the level still finds it while it lives and drops it after its life. */
    @Test void aQueuedRippleIsFoundWhileItLivesAndDroppedAfterItsLife() {
        Level level = forest();
        assertNull(level.activeRipple());
        var ripple = new com.jlogicsoftware.kimeria.effects.RippleEffect(100, 100, .75f, 120, 12, 60, 30);
        level.queueSpawn(ripple);
        level.update(0f);
        assertSame(ripple, level.activeRipple());
        level.update(1f);
        assertTrue(ripple.isRemoved());
        assertNull(level.activeRipple());
    }

    /** #402: one spark burst per pickup, the same for a coin and for a Bat; none for a second touch, none replayed after a death, cleared with the room. */
    @Test void aPickupThrowsOneSparkBurstAndDeathReplaysNothing() {
        Level level = forestThree();
        to(level, "forest-copse");
        enterTheDen(level, "forest-copse-den"); // the nearest coins (#947)
        Collectable coin = artifact(level, ItemType.COIN);
        assertEquals(0, level.pickupSparks().sparks().count());
        coin.collideWithPlayer();
        assertEquals(1, level.pickupSparks().ringCount(), "and one ring");
        level.update(0f);
        assertNull(level.activeRipple(), "no screen ripple on a pickup: the lens hid the burst");
        assertFalse(level.objects.stream().anyMatch(com.jlogicsoftware.kimeria.effects.RippleEffect.class::isInstance));
        assertEquals(PickupSparksFx.SPARKS, level.pickupSparks().sparks().count());
        assertEquals(coin.centerX(), level.pickupSparks().sparks().x(0), 0f, "from the item centre");
        assertEquals(coin.centerY(), level.pickupSparks().sparks().y(0), 0f);
        coin.collideWithPlayer();
        assertEquals(PickupSparksFx.SPARKS, level.pickupSparks().sparks().count(), "already collected: nothing more");
        level.resetCurrentRoom(player());
        assertEquals(0, level.pickupSparks().sparks().count(), "cleared with the room");
        level.update(1f);
        assertEquals(0, level.pickupSparks().sparks().count(), "the coin that returns after the death replays nothing");
        level = forestFour();
        to(level, BAT_ROOM);
        Collectable bat = artifact(level, ItemType.BAT);
        bat.collideWithPlayer();
        assertEquals(PickupSparksFx.SPARKS, level.pickupSparks().sparks().count(), "the same burst for an ingredient");
    }

    @Test void artifactPickupIsProvisionalAndDeathRestoresItWithoutChangingCoins() {
        Level level = forestFour();
        to(level, BAT_ROOM);
        Collectable bat = artifact(level, ItemType.BAT);
        bat.collideWithPlayer();
        bat.collideWithPlayer();
        assertEquals(1, artifacts.items().size());
        assertEquals(ItemType.BAT, artifacts.items().get(0).type());
        assertEquals(0, coins.get());
        assertTrue(bat.isRemoved());
        assertEquals(1f, artifacts.bossWeaponDamageMultiplier("forest-4"));
        level.resetCurrentRoom(player());
        assertTrue(artifacts.items().isEmpty());
        assertFalse(artifact(level, ItemType.BAT).isCollected());
    }

    @Test void roomExitsKeepArtifactsWithoutAutomaticCombatBonus() {
        Level level = forestFour();
        to(level, MUSHROOM_ROOM);
        artifact(level, ItemType.MUSHROOM).collideWithPlayer();
        assertEquals(1, artifacts.items().size());
        level.resetCurrentRoom(player()); // a death before leaving the room: the Mushroom is rolled back (D3)
        assertTrue(artifacts.items().isEmpty());
        artifact(level, ItemType.MUSHROOM).collideWithPlayer();
        to(level, BAT_ROOM); // leaving the room secures what it held
        level.resetCurrentRoom(player());
        assertEquals(1, artifacts.items().size(), "a death in the gorge keeps the Mushroom of the room behind");
        artifact(level, ItemType.BAT).collideWithPlayer();
        assertEquals(2, artifacts.items().size());
        assertEquals(1f, artifacts.bossWeaponDamageMultiplier("forest-4"), "Bat is still provisional");
        level.resetCurrentRoom(player());
        assertEquals(1, artifacts.items().size());
        assertEquals(ItemType.MUSHROOM, artifacts.items().get(0).type());
        artifact(level, ItemType.BAT).collideWithPlayer();
        to(level, "forest-boss");
        assertTrue(artifacts.hasFullSet("forest-4"));
        assertEquals(1f, artifacts.bossWeaponDamageMultiplier("forest-4"));
        level.resetCurrentRoom(player());
        assertFalse(level.objects.stream().anyMatch(o -> o instanceof Collectable c && c.type() == ItemType.MUSHROOM));
        assertEquals(2, artifacts.items().size());
    }

    @Test void bossRoomCanBeEnteredWithoutAnyArtifacts() {
        Level level = forestFour();
        while (level.hasNextRoom()) level.enterNextRoom(player());
        assertNotNull(level.boss());
        level.player.debugTriggerCheckpoint();
        assertEquals(Player.State.IDLE, level.player.getState(), "Debug checkpoint cannot bypass boss");
        assertTrue(artifacts.items().isEmpty());
        assertEquals(1f, artifacts.bossWeaponDamageMultiplier("forest-4"));
    }

    @Test void retryRebuildsDestroyedWallsAndMovingTrapsWithoutStaleCollisionReferences() {
        Gdx.files = new FixtureFiles(new HeadlessFiles());
        Level level = new Level(assets, game, player(), "room-test", Rectangle::new);
        var wall = level.objects.stream().filter(com.jlogicsoftware.kimeria.entity.items.Wall.class::isInstance)
            .map(com.jlogicsoftware.kimeria.entity.items.Wall.class::cast).findFirst().orElseThrow();
        level.activateTrigger(level.triggers.stream().filter(t -> t.targetId.equals("door")).findFirst().orElseThrow());
        assertTrue(wall.isRemoved());
        var platform = level.ground.fallingPlatforms.get(0);
        platform.collideWithActor(); platform.update(1.25f); platform.update(0.1f);
        assertTrue(platform.getY() > 272);
        var lift = level.ground.escalators.get(0);
        lift.update(1);
        level.queueSpawn(new com.jlogicsoftware.kimeria.effects.RippleEffect(0, 0, 1, 10, 1, 1, 1));
        level.resetCurrentRoom(player());
        assertFalse(level.ground.collisionBlocks.contains(wall));
        var restored = level.objects.stream().filter(com.jlogicsoftware.kimeria.entity.items.Wall.class::isInstance)
            .map(com.jlogicsoftware.kimeria.entity.items.Wall.class::cast).findFirst().orElseThrow();
        assertTrue(restored.isActive());
        assertTrue(level.ground.collisionBlocks.contains(restored));
        assertEquals(272, level.ground.fallingPlatforms.get(0).getY());
        assertNotSame(platform, level.ground.fallingPlatforms.get(0));
        assertNotSame(lift, level.ground.escalators.get(0));
        int count = level.objects.size();
        level.update(0);
        assertEquals(count, level.objects.size());
        assertNull(level.activeRipple());
        level.recordPickup(100);
        level.player.debugTriggerCheckpoint();
        assertTrue(keeps(level, 100));
    }

    /** The raised-sword salute at a level's end plays the exit fanfare, one music track, and no longer the "disappear" voice. */
    @Test void aCheckpointSaluteStartsTheFanfareOnceAndNoSoundEffect() {
        Gdx.files = new FixtureFiles(new HeadlessFiles()); // forest-1, a level with no boss: its end is a checkpoint
        Level level = new Level(assets, game, player(), "forest-1", Rectangle::new);
        level.player.debugTriggerCheckpoint();
        level.player.debugTriggerCheckpoint(); // already saluting: no second fanfare
        assertEquals(Player.State.DISAPPEARING, level.player.getState());
        assertEquals(1, fanfares);
        assertFalse(sounds.contains("disappear"), sounds.toString());
    }

    @Test void fadeFreezesAtBlackAndSwitchesOnceEvenAfterLongFrame() {
        RoomFade fade = new RoomFade();
        AtomicInteger switches = new AtomicInteger();
        fade.start();
        fade.update(0.125f, switches::incrementAndGet);
        assertEquals(0.5f, fade.alpha());
        fade.update(4f, switches::incrementAndGet);
        assertTrue(fade.active());
        assertEquals(1f, fade.alpha());
        assertEquals(1, switches.get());
        fade.update(0.125f, switches::incrementAndGet);
        assertEquals(0.5f, fade.alpha());
        fade.update(0.125f, switches::incrementAndGet);
        assertFalse(fade.active());
        assertEquals(0f, fade.alpha());
        assertEquals(1, switches.get());
        fade.start(); fade.cancel(); fade.update(1, switches::incrementAndGet);
        assertEquals(1, switches.get());
    }
    /** #856 (D205): from the long room, puts the hero on the decoy of {@code den} and goes in (the side room is built fresh, the long room waits as it was left). */
    private void enterTheDen(Level level, String den) {
        var decoy = level.roomLayout.decoyNamed(den);
        stand(level, decoy.rect());
        assertTrue(level.atDecoy(), "the hero stands in the decoy");
        level.beginLeaving();
        level.enterNextRoom(player());
        assertTrue(level.inSideRoom());
    }

    /** From inside the side room: its own portal leads back to the long room, beside the decoy, and secures what was won there. */
    private void leaveTheDen(Level level, String den) {
        stand(level, level.roomLayout.rooms.get(level.roomLayout.decoyNamed(den).sideRoom()).exit());
        assertTrue(level.atRoomExit(), "the side room's own portal");
        level.beginLeaving();
        level.enterNextRoom(player());
        assertFalse(level.inSideRoom());
    }

    /** Puts the hero's body centre on the middle of {@code r}. */
    private static void stand(Level level, Rectangle r) {
        level.player.position.set(r.x + r.width / 2 - Player.BODY_OFFSET_X - Player.BODY_WIDTH / 2f, r.y + r.height / 2 - Player.BODY_OFFSET_Y - Player.BODY_HEIGHT / 2f);
    }

    private void collect(Level level, ItemType... types) {
        var wanted = java.util.Set.of(types);
        new java.util.ArrayList<>(level.objects).stream()
            .filter(Collectable.class::isInstance).map(Collectable.class::cast)
            .filter(c -> wanted.contains(c.type())).forEach(Collectable::collideWithPlayer);
    }

    private com.jlogicsoftware.kimeria.entity.WorldObject roomOwner(Level level, int id) { return level.memory.owners.get(id); }

    @Test void carryableHandoffUsesSupportedRoomPlacementAndClearsBothHolderReferences() throws Exception {
        Level level = practice();
        var tool = level.objects.stream().filter(com.jlogicsoftware.kimeria.entity.items.Carryable.class::isInstance)
            .map(com.jlogicsoftware.kimeria.entity.items.Carryable.class::cast)
            .filter(carryable -> carryable.id == 116).findFirst().orElseThrow();
        Player oldPlayer = level.player;
        var carriedField = Player.class.getDeclaredField("carried");
        carriedField.setAccessible(true);
        var authoredCollisionBlocks = new java.util.ArrayList<>(level.ground.collisionBlocks);
        level.ground.collisionBlocks.clear();
        level.ground.collisionBlocks.add(com.jlogicsoftware.kimeria.entity.environment.CollisionBlock.platform(48, 320, 12, 16));
        assertNull(level.ground.findSafeCarryablePlacement(12, level.player.size), "A support too narrow for the full tool footprint is not a safe fallback");
        level.ground.collisionBlocks.clear();
        level.ground.collisionBlocks.add(com.jlogicsoftware.kimeria.entity.environment.CollisionBlock.platform(400, 320, 200, 16));
        assertNull(level.ground.findSafeCarryablePlacement(12, level.player.size), "A distant wide floor is outside the reachable entrance search");
        level.ground.collisionBlocks.clear();
        level.ground.collisionBlocks.addAll(authoredCollisionBlocks);
        var blockedAnchor = com.jlogicsoftware.kimeria.entity.environment.CollisionBlock.wall(64, 308, 12, 12);
        var higherSupport = com.jlogicsoftware.kimeria.entity.environment.CollisionBlock.platform(64, 240, 96, 16);
        level.ground.collisionBlocks.add(blockedAnchor);
        level.ground.collisionBlocks.add(higherSupport);
        carriedField.set(oldPlayer, tool);
        oldPlayer.position.set(250, 272); // The held hand is over the authored quicksand pit.
        tool.pickUp(oldPlayer);
        oldPlayer.releaseCarriedForRoomSecure();
        assertNull(oldPlayer.carriedObject());
        assertFalse(tool.isHeld());
        assertSupportedAndRetrievable(level, tool);

        oldPlayer.position.set(1260, 272); // The held hand would cross the room boundary here.
        carriedField.set(oldPlayer, tool);
        tool.pickUp(oldPlayer);
        oldPlayer.releaseCarriedForRoomSecure();
        assertNull(oldPlayer.carriedObject());
        assertFalse(tool.isHeld());
        assertSupportedAndRetrievable(level, tool);

        carriedField.set(oldPlayer, tool);
        tool.pickUp(oldPlayer);

        level.enterNextRoom(player());

        assertNull(oldPlayer.carriedObject());
        assertFalse(tool.isHeld());
        assertEquals(0, level.objects.stream().filter(com.jlogicsoftware.kimeria.entity.items.Carryable.class::isInstance)
            .map(com.jlogicsoftware.kimeria.entity.items.Carryable.class::cast)
            .filter(carryable -> carryable.id == 116).count());

        level.returnForCollection(player());
        var restored = level.objects.stream().filter(com.jlogicsoftware.kimeria.entity.items.Carryable.class::isInstance)
            .map(com.jlogicsoftware.kimeria.entity.items.Carryable.class::cast)
            .filter(carryable -> carryable.id == 116).findFirst().orElseThrow();
        assertFalse(restored.isHeld());
        assertSupportedAndRetrievable(level, restored);
        float restingY = restored.getY();
        for (int step = 0; step < 180; step++) restored.update(1f / 60f);
        assertFalse(restored.isRemoved());
        assertEquals(restingY, restored.getY(), .01f, "Room updates must keep the released tool supported");
        assertEquals(new Vector2(76, 308), new Vector2(restored.getX(), restored.getY()),
            "A blocked entrance anchor should use adjacent space on the same reachable floor");
        assertFalse(new Rectangle(64, 308, 12, 12).overlaps(restored.bounds()));
        assertTrue(restored.getY() > higherSupport.getY(), "A nearby high ledge is not a preferred handoff surface");
    }

    @Test void thrownCarryableKeepsItsLatestVelocityAndFreezesWhileItsRoomIsInactive() throws Exception {
        Level level = practice();
        var tools = java.util.List.of(
            (com.jlogicsoftware.kimeria.entity.items.Carryable) roomOwner(level, 116),
            (com.jlogicsoftware.kimeria.entity.items.Carryable) roomOwner(level, 117));
        tools.get(0).release(80, 308, true, true);
        tools.get(1).release(96, 308, true, true);
        var secured = tools.stream().map(com.jlogicsoftware.kimeria.entity.items.Carryable::snapshot).toList();
        level.enterNextRoom(player());
        for (int step = 0; step < 60; step++) level.update(1f / 60f);
        assertEquals(secured, tools.stream().map(com.jlogicsoftware.kimeria.entity.items.Carryable::snapshot).toList(),
            "Inactive stone and carryable torch owners do not advance their thrown motion");

        level.prepareHealer();
        level.returnForCollection(player());
        for (int index = 0; index < tools.size(); index++) {
            var resumed = (com.jlogicsoftware.kimeria.entity.items.Carryable) roomOwner(level, 116 + index);
            assertEquals(secured.get(index), resumed.snapshot(), "Revisit restores position, velocity, thrown, and removed fields");
            resumed.update(.05f);
            assertTrue(resumed.getX() > secured.get(index).x(), "A restored thrown tool resumes its saved motion");
        }
    }

    @Test void fixedTorchAndItsLeverRestoreTheOwnedFireStateAndCanToggleAgain() throws Exception {
        Level level = practice();
        var dimTarget = new com.jlogicsoftware.kimeria.tiled.TiledObject();
        dimTarget.id = 2011; dimTarget.type = "Actionable"; dimTarget.name = "shared-light";
        dimTarget.x = 160; dimTarget.y = 240; dimTarget.width = 12; dimTarget.height = 12;
        dimTarget.properties.put("type", "Torch"); dimTarget.properties.put("Intensity", "0");
        var brightTarget = new com.jlogicsoftware.kimeria.tiled.TiledObject();
        brightTarget.id = 2012; brightTarget.type = "Actionable"; brightTarget.name = "shared-light";
        brightTarget.x = 192; brightTarget.y = 240; brightTarget.width = 12; brightTarget.height = 12;
        brightTarget.properties.put("type", "Torch"); brightTarget.properties.put("Intensity", "80");
        level.map().layer("SpawnPoints").add(dimTarget);
        level.map().layer("SpawnPoints").add(brightTarget);
        level.resetCurrentRoom(player());
        var torch = (Torch) roomOwner(level, 119);
        var firstShared = (Torch) roomOwner(level, 2011);
        var secondShared = (Torch) roomOwner(level, 2012);
        firstShared.performAction();
        assertEquals(200, firstShared.intensity());
        assertEquals(80, secondShared.intensity(), "Owners with one target name keep separate authored-ID snapshots");
        var trigger = level.triggers.stream().filter(t -> t.targetId.equals("practice-light")).findFirst().orElseThrow();
        assertFalse(torch.isBurning());
        level.activateTrigger(trigger);
        assertTrue(torch.isBurning());
        assertEquals(200, torch.intensity());

        level.enterNextRoom(player());
        level.prepareHealer();
        level.returnForCollection(player());
        var restoredTorch = (Torch) roomOwner(level, 119);
        assertTrue(restoredTorch.isBurning());
        assertEquals(200, restoredTorch.intensity());
        assertEquals(200, ((Torch) roomOwner(level, 2011)).intensity());
        assertEquals(80, ((Torch) roomOwner(level, 2012)).intensity());
        var restoredTrigger = level.triggers.stream().filter(t -> t.targetId.equals("practice-light")).findFirst().orElseThrow();
        level.activateTrigger(restoredTrigger);
        assertFalse(restoredTorch.isBurning(), "The lever derives its state from the restored torch and toggles it off");
        assertEquals(0, restoredTorch.intensity());

        level.resetCurrentRoom(player());
        restoredTorch = (Torch) roomOwner(level, 119);
        assertTrue(restoredTorch.isBurning(), "Death rollback restores the last secured lit state");
        restoredTrigger = level.triggers.stream().filter(t -> t.targetId.equals("practice-light")).findFirst().orElseThrow();
        level.activateTrigger(restoredTrigger);

        level.enterNextRoom(player());
        level.prepareHealer();
        level.returnForCollection(player());
        restoredTorch = (Torch) roomOwner(level, 119);
        assertFalse(restoredTorch.isBurning());
        assertEquals(0, restoredTorch.intensity());

        Level fresh = practice();
        assertFalse(((Torch) roomOwner(fresh, 119)).isBurning(), "A fresh Level starts from authored torch state");
    }

    private void assertSupportedAndRetrievable(Level level, com.jlogicsoftware.kimeria.entity.items.Carryable carryable) {
        assertTrue(level.ground.bounds().contains(carryable.bounds()));
        assertFalse(level.ground.blocksObject(carryable.bounds(), true));
        assertTrue(level.ground.collisionBlocks.stream().filter(block -> block.isActive() && !block.isQuickSand())
            .anyMatch(block -> Math.abs(carryable.getY() + carryable.getHeight() - block.getY()) <= .1f
                && carryable.getX() >= block.getX()
                && carryable.getX() + carryable.getWidth() <= block.getX() + block.getWidth()),
            "The full carryable footprint needs stable collision support");
    }

    @Test void forestFourRegistersBatAndMushroomAsItsOptionalIngredients() {
        Level level = forestFour();
        to(level, MUSHROOM_ROOM);
        assertEquals(java.util.Set.of(ItemType.BAT, ItemType.MUSHROOM), artifacts.requiredForLevel("forest-4"));
        assertNotNull(artifact(level, ItemType.MUSHROOM));
        assertTrue(level.objects.stream().noneMatch(o -> o instanceof Collectable c && c.type() == ItemType.BAT), "the Bat lies in a later room");
        to(level, BAT_ROOM);
        assertNotNull(artifact(level, ItemType.BAT));
        assertTrue(artifacts.requiredForLevel("forest-3").isEmpty(), "forest-3 no longer sells an elixir: its ingredients, price and healer moved");
    }

    @Test void canBrewFollowsTheLevelsIngredientsRegistry() {
        coins.set(25);
        Level level = forestFour();
        to(level, BAT_ROOM);
        collect(level, ItemType.BAT);
        toTheHealer(level);
        level.prepareHealer();
        assertFalse(level.canBrew(), "forest-4 requires Bat and Mushroom");
        artifacts.requireForLevel("forest-4", java.util.Set.of(ItemType.BAT));
        assertTrue(level.canBrew(), "A level whose ingredients are only Bat is gated by that");
        artifacts.requireForLevel("forest-4", java.util.Set.of());
        assertFalse(level.canBrew(), "No required ingredients never qualifies");
    }

    @Test void healerTakesThePriceOnceAndLeavesTheSurplus() {
        coins.set(20); // Coins of the earlier Forest levels count (D227): forest-4 holds three in its dens (#960).
        Level level = forestFour();
        assertEquals(3, level.forestCoinTotal());
        to(level, MUSHROOM_ROOM);
        collect(level, ItemType.MUSHROOM);
        to(level, BAT_ROOM);
        collect(level, ItemType.BAT);
        assertFalse(level.canBrew(), "no healer ahead of the gorge's ledge yet, and the Bat is not secured");
        toTheHealer(level);
        level.prepareHealer();
        assertEquals(20, coins.get());
        assertEquals(6, level.coinPrice(), "the elixir's price: the healer's lines (HEALER_*, which count it on the fingers in all five catalogs) must change with it");
        coins.set(5);
        assertFalse(level.canBrew(), "one coin short");
        assertFalse(level.brewElixir());
        assertEquals(5, coins.get(), "a refusal takes nothing");
        coins.set(6);
        assertTrue(level.canBrew(), "exactly the price");
        coins.set(25);
        assertTrue(level.canBrew());
        assertTrue(level.brewElixir());
        assertEquals(19, coins.get());
        assertTrue(artifacts.items().isEmpty());
        assertTrue(artifacts.hasFullSet("forest-4"), "Payment must not erase the collection result");
        assertEquals(3, artifacts.bossWeaponDamageMultiplier("forest-4"));
        assertEquals(1, artifacts.bossWeaponDamageMultiplier("forest-1"));
        assertFalse(level.brewElixir());
        assertEquals(19, coins.get());
        level.commitBossEncounter();
        assertThrows(IllegalStateException.class, () -> level.returnForCollection(player()));
        to(level, "forest-boss");
        level.resetCurrentRoom(player());
        assertEquals(3, artifacts.bossWeaponDamageMultiplier("forest-4"));
        assertFalse(level.healerAhead());
        level.bossDefeated();
        assertEquals(1, artifacts.bossWeaponDamageMultiplier("forest-4"));
    }

    /** D304: the healer sells fireballs apart from the elixir: five coins and nothing else, once, whatever the elixir has done. */
    @Test void theFireballsCostFiveCoinsAloneAndTheElixirNeedsItsIngredientsAsBefore() {
        coins.set(11);
        Level level = forestFour();
        assertEquals(5, level.fireballPrice(), "the fireballs' price: HEALER_FIREBALLS counts it on the fingers in all five catalogs and must change with it");
        assertEquals(6, level.coinPrice(), "the elixir's price: the healer's lines (HEALER_*, which count it on the fingers in all five catalogs) must change with it");
        assertEquals(level.coinPrice() + level.fireballPrice(), 11, "the eleven coins of the Forest buy both");
        assertEquals(0, forest().fireballPrice(), "a level with no price sells none");
        assertFalse(forest().canBuyFireballs());
        assertFalse(level.canBuyFireballs(), "the healer is not ahead in the first room");
        assertFalse(level.buyFireballs());
        assertEquals(11, coins.get());
        to(level, MUSHROOM_ROOM);
        collect(level, ItemType.MUSHROOM);
        to(level, BAT_ROOM);
        collect(level, ItemType.BAT);
        toTheHealer(level);
        level.prepareHealer();
        assertTrue(level.canBrew());
        assertTrue(level.canBuyFireballs());
        assertTrue(level.buyFireballs());
        assertEquals(6, coins.get(), "five coins paid");
        assertEquals(4, level.rangedStock.count());
        assertEquals(4, level.rangedStock.capacity());
        assertFalse(level.canBuyFireballs(), "once per boss encounter");
        assertFalse(level.buyFireballs());
        assertEquals(6, coins.get());
        assertTrue(level.canBrew(), "the elixir is still his: the coins left are its price");
        assertTrue(level.brewElixir());
        assertEquals(0, coins.get());
        assertEquals(4, level.rangedStock.count(), "drinking the elixir changes no fireball");
    }

    /** D304: five coins and no ingredient buy the fireballs but not the elixir; four coins buy neither; ten coins buy one of the two. */
    @Test void theFireballsAreSoldWithoutTheIngredientsAndEachPurchaseNeedsItsOwnCoins() {
        coins.set(5);
        Level level = forestFour();
        toTheHealer(level);
        level.prepareHealer();
        assertFalse(level.canBrew(), "no ingredient");
        assertTrue(level.canBuyFireballs());
        coins.set(4);
        assertFalse(level.canBuyFireballs(), "one coin short");
        assertFalse(level.buyFireballs());
        assertEquals(4, coins.get(), "a refusal takes nothing");
        assertEquals(3, level.rangedStock.count());
        coins.set(5);
        assertTrue(level.buyFireballs());
        assertEquals(0, coins.get());
        assertEquals(4, level.rangedStock.count());

        for (boolean fireballsFirst : new boolean[]{true, false}) { // ten coins pay for one of the two, in either order
            artifacts.clear(); coins.set(10);
            Level both = forestFour();
            to(both, MUSHROOM_ROOM);
            collect(both, ItemType.MUSHROOM);
            to(both, BAT_ROOM);
            collect(both, ItemType.BAT);
            toTheHealer(both);
            both.prepareHealer();
            if (fireballsFirst) {
                assertTrue(both.buyFireballs());
                assertEquals(5, coins.get());
                assertFalse(both.canBrew(), "five coins are short of the elixir's six");
            } else {
                assertTrue(both.brewElixir());
                assertEquals(4, coins.get());
                assertFalse(both.canBuyFireballs(), "four coins are short of the fireballs' five");
            }
        }
    }

    /** D304: the purchase fills the stock to four from whatever it held, holds through a retry of the boss and ends, cut to three, when the boss falls. */
    @Test void theFourthFireballLastsFromThePurchaseToTheBossesDefeat() {
        for (int held = 0; held <= 3; held++) {
            artifacts.clear(); coins.set(5);
            Level level = forestFour();
            level.rangedStock.restore(held);
            toTheHealer(level);
            level.prepareHealer();
            assertTrue(level.buyFireballs());
            assertEquals(4, level.rangedStock.count(), "held " + held + ": a full refill and one more");
            level.commitBossEncounter();
            to(level, "forest-boss");
            assertEquals(4, level.rangedStock.count());
            level.rangedStock.spend(); level.rangedStock.spend(); level.rangedStock.spend();
            level.resetCurrentRoom(player());
            assertEquals(4, level.rangedStock.count(), "a retry of the boss gives the four charges again, held " + held);
            level.rangedStock.spend();
            level.bossDefeated();
            assertEquals(3, level.rangedStock.capacity(), "three again once the boss has fallen");
            assertEquals(3, level.rangedStock.count(), "a stock of three is kept");
            assertFalse(level.rangedStock.bonus());
        }
        artifacts.clear(); coins.set(5);
        Level full = forestFour();
        toTheHealer(full);
        full.prepareHealer();
        full.buyFireballs();
        full.commitBossEncounter();
        to(full, "forest-boss");
        full.bossDefeated();
        assertEquals(3, full.rangedStock.count(), "four is cut to three");
        assertFalse(full.rangedStock.refill(), "and three is full in every level after");
    }

    /** D304: a refill pickup respects the capacity of the moment: it waits at four while the healer's fireballs last. */
    @Test void aRefillPickupFillsToTheCurrentCapacityOnly() {
        Level level = forestFour();
        var refill = new com.jlogicsoftware.kimeria.entity.items.FireballRefill(assets, game, level.rangedStock, () -> { }, 0, 0);
        assertTrue(refill.inventoryFull(), "three of three");
        level.rangedStock.buyBonus();
        assertTrue(refill.inventoryFull(), "the stock holds four of four");
        level.rangedStock.spend();
        level.rangedStock.spend();
        assertFalse(refill.inventoryFull(), "two of four: there is room");
        refill.collideWithPlayer();
        assertTrue(refill.isRemoved());
        assertEquals(3, level.rangedStock.count());
        level.rangedStock.endBonus();
        assertTrue(level.rangedStock.isFull(), "three of three once the boss has fallen");
    }

    @Test void coinsCannotReplaceAMissingIngredient() {
        for (ItemType missing : new ItemType[]{ItemType.BAT, ItemType.MUSHROOM}) {
            artifacts.clear(); coins.set(999);
            Level level = forestFour();
            ItemType[] wanted = java.util.Arrays.stream(ItemType.values())
                .filter(t -> t != missing).toArray(ItemType[]::new);
            collect(level, wanted);
            to(level, MUSHROOM_ROOM);
            collect(level, wanted); // the Mushroom, unless it is the missing one
            to(level, BAT_ROOM);
            collect(level, wanted); // the Bat, unless it is the missing one
            toTheHealer(level);
            level.prepareHealer();
            assertFalse(level.canBrew(), "Missing " + missing);
            assertFalse(level.brewElixir());
            assertEquals(1, artifacts.bossWeaponDamageMultiplier("forest-4"));
        }
    }

    @Test void collectionTripsKeepKillsTrapsAndUniqueCoinsAndRollbackOnlyNewPickups() throws Exception {
        Level level = forestFour();
        var bat = new com.jlogicsoftware.kimeria.tiled.TiledObject(); // a survivor beside the shipped room's own monsters
        bat.id = 2020; bat.type = "Bat"; bat.x = HUSH_X + 900; bat.y = 160; bat.width = 16; bat.height = 16;
        bat.properties.put("isVertical", "true"); bat.properties.put("offNeg", "1"); bat.properties.put("offPos", "1");
        level.map().layer("SpawnPoints").add(bat);
        var coin = new com.jlogicsoftware.kimeria.tiled.TiledObject(); // the level authors no coin: one of its own kind in the first room
        coin.id = 2021; coin.type = "Collectable"; coin.name = "Coin"; coin.x = HUSH_X + 200; coin.y = 272; coin.width = 16; coin.height = 16;
        level.map().layer("SpawnPoints").add(coin);
        level.resetCurrentRoom(player());
        var enemies = level.objects.stream().filter(com.jlogicsoftware.kimeria.entity.enemy.Enemy.class::isInstance)
            .map(o -> (com.jlogicsoftware.kimeria.entity.enemy.Enemy<?>) o).toList();
        // The Bat survives (it keeps the place it is moved to); the yellow mob is defeated.
        var surviving = enemies.stream().filter(com.jlogicsoftware.kimeria.entity.enemy.Bat.class::isInstance).findFirst().orElseThrow();
        var killed = enemies.stream().filter(com.jlogicsoftware.kimeria.entity.enemy.YellowMob.class::isInstance).findFirst().orElseThrow();
        long enemiesLeft = enemies.size() - 1;
        killed.collidedWithActor(true); // Secure a real defeat before its death animation ends.
        surviving.position.x += 8;
        float survivorX = surviving.getX();
        collect(level, ItemType.COIN);
        assertEquals(1, coins.get());
        // Deliberately miss the Mushroom and the Bat. (The forest no longer holds a Bomb, D128: its secured state is tested on bomb-rooms-test.)
        int visited = toTheHealer(level);
        level.prepareHealer();
        assertFalse(level.canBrew());
        assertTrue(keeps(level, 2021));
        for (int trip = 0; trip < 3; trip++) {
            level.returnForCollection(player());
            assertEquals(new Vector2(HUSH_X + 8, 256), level.player.position, "the way back (#959): no coin or ingredient is held enough, so the first room");
            assertEquals(1, coins.get());
            assertFalse(level.objects.contains(killed));
            if (trip == 0) {
                assertTrue(level.objects.contains(surviving));
                assertEquals(survivorX, surviving.getX());
            }
            assertTrue(level.objects.stream().noneMatch(o -> o instanceof Collectable c && c.type() == ItemType.COIN), "the coin carried out is gone for good");
            level.resetCurrentRoom(player()); // Old coins and kills are secured; nothing here is provisional.
            assertEquals(enemiesLeft, level.objects.stream().filter(com.jlogicsoftware.kimeria.entity.enemy.Enemy.class::isInstance).count());
            to(level, MUSHROOM_ROOM);
            collect(level, ItemType.MUSHROOM);
            assertEquals(1, artifacts.items().size());
            level.resetCurrentRoom(player()); // The new Mushroom is provisional.
            assertTrue(artifacts.items().isEmpty());
            assertNotNull(artifact(level, ItemType.MUSHROOM));
            toTheHealer(level);
            level.prepareHealer();
            assertEquals(visited, level.memory.visits.size(),
                "Secured snapshots remain bounded to the visited rooms (the boss's is not among them) across repeated returns");
        }
        level.returnForCollection(player()); to(level, MUSHROOM_ROOM);
        collect(level, ItemType.MUSHROOM);
        to(level, BAT_ROOM);
        collect(level, ItemType.BAT);
        toTheHealer(level);
        level.prepareHealer();
        assertFalse(level.canBrew(), "the sixth coin lies in an earlier level (D230, D243)");
        coins.set(6);
        assertTrue(level.canBrew());
    }

    @Test void collectionReturnsKeepOneLiveInstancePerAuthoredCarryableId() {
        Level level = practice();
        for (int trip = 0; trip < 3; trip++) {
            level.enterNextRoom(player());
            level.prepareHealer();
            level.returnForCollection(player());
            assertEquals(1, level.objects.stream().filter(com.jlogicsoftware.kimeria.entity.items.Carryable.class::isInstance)
                .map(com.jlogicsoftware.kimeria.entity.items.Carryable.class::cast).filter(c -> c.id == 116).count(),
                "Each activated room has one live instance per authored carryable ID");
        }
    }

    @Test void healerRecognitionBelongsToLiveLevelAcrossReturnAndRoomDeath() {
        Level level = forestFour();
        assertThrows(IllegalStateException.class, level::beginPreBossHealerMeeting);
        to(level, MUSHROOM_ROOM);
        assertThrows(IllegalStateException.class, level::beginPreBossHealerMeeting, "the roots are not before the healer");
        toTheHealer(level);
        assertTrue(level.healerAhead());
        level.prepareHealer(); // Preparation alone does not consume the first meeting.
        assertFalse(level.beginPreBossHealerMeeting());

        level.resetCurrentRoom(player());
        level.prepareHealer();
        assertTrue(level.beginPreBossHealerMeeting(), "A room death keeps recognition for the live level");
        level.returnForCollection(player());
        toTheHealer(level);
        level.prepareHealer();
        assertTrue(level.beginPreBossHealerMeeting(), "Collection return keeps recognition");

        Level restarted = forestFour();
        toTheHealer(restarted);
        restarted.prepareHealer();
        assertFalse(restarted.beginPreBossHealerMeeting(), "A fresh Level starts a new encounter");
    }

    /** The spent-trap half of the collection trips the forest no longer has (D128: its Bomb became a leg-hold, which keeps no state): a detonated Bomb stays spent on every return. */
    @Test void aDetonatedBombStaysSpentAcrossCollectionTrips() {
        Level level = bombRooms();
        Bomb bomb = level.objects.stream().filter(Bomb.class::isInstance).map(Bomb.class::cast).findFirst().orElseThrow();
        bomb.collideWithPlayer(); bomb.update(TrapWarnings.DEFAULT_WARNING_SECONDS * 1.01f);
        assertTrue(bomb.isRemoved());
        level.enterNextRoom(player()); level.prepareHealer();
        for (int trip = 0; trip < 3; trip++) {
            level.returnForCollection(player());
            assertTrue(level.objects.stream().noneMatch(o -> o instanceof Bomb && !o.isRemoved()), "trip " + trip + ": a spent Bomb is not rebuilt");
            level.resetCurrentRoom(player());
            assertTrue(level.objects.stream().noneMatch(o -> o instanceof Bomb && !o.isRemoved()), "trip " + trip + ": nor by a retry");
            level.enterNextRoom(player()); level.prepareHealer();
        }
    }

    @Test void warnedTrapResumesItsSavedCountdownOnReturnAndRestoresItAfterRoomDeath() {
        Level level = bombRooms();
        Bomb trap = level.objects.stream().filter(Bomb.class::isInstance).map(Bomb.class::cast).findFirst().orElseThrow();
        trap.collideWithPlayer(); trap.update(TrapWarnings.DEFAULT_WARNING_SECONDS * .4f);
        level.enterNextRoom(player()); level.prepareHealer(); level.returnForCollection(player());
        Bomb revisited = level.objects.stream().filter(Bomb.class::isInstance).map(Bomb.class::cast).findFirst().orElseThrow();
        assertEquals(trap.snapshot(), revisited.snapshot());
        revisited.update(TrapWarnings.DEFAULT_WARNING_SECONDS * .2f);
        level.resetCurrentRoom(player());
        Bomb retry = level.objects.stream().filter(Bomb.class::isInstance).map(Bomb.class::cast).findFirst().orElseThrow();
        assertEquals(trap.snapshot(), retry.snapshot());
        retry.update(TrapWarnings.DEFAULT_WARNING_SECONDS * .61f);
        assertTrue(retry.isRemoved());
    }

    @Test void burnedBatApproachAndSwitchChainsAreRestoredOnEveryCollectionTrip() throws Exception {
        Level level = forestFour();
        // Exercise a linked chain in the first room, where the way back leads (#959), without exempting any state.
        var platform = new com.jlogicsoftware.kimeria.tiled.TiledObject();
        platform.id = 2000; platform.type = "FallingPlatform";
        platform.x = HUSH_X + 864; platform.y = 256; platform.width = 32; platform.height = 16;
        level.map().layer("SpawnPoints").add(platform);
        var trigger = new com.jlogicsoftware.kimeria.tiled.TiledObject();
        trigger.id = 2001; trigger.type = "Trigger"; trigger.name = "approach";
        trigger.x = HUSH_X + 544; trigger.y = 288; trigger.width = 32; trigger.height = 32;
        level.map().layer("SpawnPoints").add(trigger);
        var wall = new com.jlogicsoftware.kimeria.tiled.TiledObject();
        wall.id = 2002; wall.type = "Actionable"; wall.name = "approach";
        wall.x = HUSH_X + 864; wall.y = 272; wall.width = 32; wall.height = 48;
        wall.properties.put("type", "Wall");
        level.map().layer("SpawnPoints").add(wall);
        var lift = new com.jlogicsoftware.kimeria.tiled.TiledObject();
        lift.id = 2003; lift.type = "Escalator"; lift.name = "approach";
        lift.x = HUSH_X + 888; lift.y = 272; lift.width = 32; lift.height = 16;
        lift.properties.put("offPos", "2");
        level.map().layer("SpawnPoints").add(lift);
        level.resetCurrentRoom(player());
        var initialFalling = level.ground.fallingPlatforms.get(0);
        assertEquals(256, initialFalling.getY());
        assertTrue(level.objects.stream().noneMatch(o -> o instanceof Collectable c && c.type() == ItemType.BAT), "the Bat lies in the gorge");
        var initialDoor = level.objects.stream().filter(com.jlogicsoftware.kimeria.entity.items.Wall.class::isInstance)
            .map(com.jlogicsoftware.kimeria.entity.items.Wall.class::cast).findFirst().orElseThrow();
        var initialLift = level.ground.escalators.get(0);
        assertTrue(initialDoor.isActive());
        assertEquals(com.jlogicsoftware.kimeria.entity.objects.Escalator.State.RUN, initialLift.getState());
        initialLift.update(1.5f);
        initialLift.update(.01f);
        assertEquals(-1, initialLift.snapshot().direction());
        assertFalse(initialLift.snapshot().facingRight(), "mirrored while it moves left (D325)");
        float savedLiftX = initialLift.getX();
        level.activateTrigger(level.triggers.stream().filter(t -> t.targetId.equals("approach")).findFirst().orElseThrow());
        assertTrue(initialDoor.isRemoved());
        assertEquals(com.jlogicsoftware.kimeria.entity.objects.Escalator.State.RUN, initialLift.getState(), "it runs until the light has come (D332)");
        level.magic.update(LeverMagic.WAVE_MAX_SECONDS);
        assertEquals(com.jlogicsoftware.kimeria.entity.objects.Escalator.State.IDLE, initialLift.getState());
        var expectedLiftSnapshot = initialLift.snapshot();
        initialFalling.collideWithActor(); initialFalling.update(2); initialFalling.update(2);
        assertTrue(initialFalling.isRemoved());
        toTheHealer(level);
        level.prepareHealer(); level.returnForCollection(player()); to(level, "forest-hush");
        assertTrue(roomOwner(level, 2002).isRemoved());
        assertFalse(level.ground.collisionBlocks.contains(roomOwner(level, 2002)), "The removed wall must not block collision");
        assertTrue(roomOwner(level, 2000).isRemoved(), "A spent one-shot platform remains spent after collection return");
        assertFalse(level.ground.fallingPlatforms.contains(roomOwner(level, 2000)), "Removed platform is pruned from live lists");
        var restoredLift = level.ground.escalators.get(0);
        assertEquals(com.jlogicsoftware.kimeria.entity.objects.Escalator.State.IDLE, restoredLift.getState());
        assertEquals(savedLiftX, restoredLift.getX());
        assertEquals(expectedLiftSnapshot, restoredLift.snapshot(), "Direction, activity, facing, and animation time survive return");

        var expectedLiftState = com.jlogicsoftware.kimeria.entity.objects.Escalator.State.IDLE;
        for (int trip = 0; trip < 3; trip++) {
            var approachTrigger = level.triggers.stream().filter(t -> t.targetId.equals("approach")).findFirst().orElseThrow();
            assertEquals("approach", restoredLift.getTargetId());
            var beforeToggle = restoredLift.getState();
            level.activateTrigger(approachTrigger);
            level.magic.update(LeverMagic.WAVE_MAX_SECONDS);
            assertNotEquals(beforeToggle, restoredLift.getState(), "The restored trigger must still toggle its linked lift");
            expectedLiftState = restoredLift.getState();
            restoredLift.update(.2f);
            savedLiftX = restoredLift.getX();
            expectedLiftSnapshot = restoredLift.snapshot();
            toTheHealer(level);
            level.prepareHealer();
            level.returnForCollection(player()); to(level, "forest-hush");
            restoredLift = level.ground.escalators.get(0);
            assertTrue(roomOwner(level, 2002).isRemoved());
            assertTrue(roomOwner(level, 2000).isRemoved());
            assertFalse(level.ground.fallingPlatforms.contains(roomOwner(level, 2000)));
            assertEquals(expectedLiftState, restoredLift.getState());
            assertEquals(savedLiftX, restoredLift.getX());
            assertEquals(expectedLiftSnapshot, restoredLift.snapshot(), "The latest bounded room snapshot wins after each trip");
        }
        assertEquals(0, coins.get());
        assertTrue(artifacts.items().isEmpty());
    }

    @Test void collapsedOneShotPlatformRemainsCollapsedOnCollectionReturnAndDeath() throws Exception {
        Level level = forestFour();
        var platformObject = new com.jlogicsoftware.kimeria.tiled.TiledObject();
        platformObject.id = 2010; platformObject.type = "FallingPlatform";
        platformObject.x = HUSH_X + 864; platformObject.y = 256; platformObject.width = 32; platformObject.height = 16;
        level.map().layer("SpawnPoints").add(platformObject);
        level.resetCurrentRoom(player());
        var first = (com.jlogicsoftware.kimeria.entity.objects.FallingPlatform) roomOwner(level, 2010);
        first.collideWithActor(); first.update(8f); first.update(2f);
        assertTrue(first.isRemoved());

        toTheHealer(level);
        level.prepareHealer();
        level.returnForCollection(player()); to(level, "forest-hush");
        var afterReturn = (com.jlogicsoftware.kimeria.entity.objects.FallingPlatform) roomOwner(level, 2010);
        assertNotSame(first, afterReturn);
        assertTrue(afterReturn.isRemoved());
        assertTrue(level.ground.fallingPlatforms.isEmpty());
        afterReturn.collideWithActor(); // A removed platform cannot be rearmed by contact.
        assertTrue(afterReturn.isRemoved());

        level.resetCurrentRoom(player());
        var afterDeath = (com.jlogicsoftware.kimeria.entity.objects.FallingPlatform) roomOwner(level, 2010);
        assertNotSame(afterReturn, afterDeath);
        assertTrue(afterDeath.isRemoved(), "Death restores the latest secured collapsed snapshot");
        assertFalse(level.ground.fallingPlatforms.contains(afterDeath));
    }

    @Test void fallingPlatformWarningSnapshotResumesFreshAndFreezesWhileInactive() throws Exception {
        Level level = forestFour();
        var platformObject = new com.jlogicsoftware.kimeria.tiled.TiledObject();
        platformObject.id = 2011; platformObject.type = "FallingPlatform";
        platformObject.x = HUSH_X + 864; platformObject.y = 256; platformObject.width = 32; platformObject.height = 16;
        level.map().layer("SpawnPoints").add(platformObject);
        level.resetCurrentRoom(player());
        var first = (com.jlogicsoftware.kimeria.entity.objects.FallingPlatform) roomOwner(level, 2011);
        first.collideWithActor();
        first.update(.2f);
        var securedWarning = first.snapshot();
        toTheHealer(level);
        for (int frame = 0; frame < 90; frame++) level.update(1f / 60f);
        assertEquals(securedWarning, first.snapshot(), "Inactive room objects do not advance");

        level.prepareHealer();
        level.returnForCollection(player()); to(level, "forest-hush");
        var warningResume = (com.jlogicsoftware.kimeria.entity.objects.FallingPlatform) roomOwner(level, 2011);
        assertNotSame(first, warningResume);
        assertEquals(securedWarning, warningResume.snapshot());
        level.update(.01f); // Flush the freshly reconstructed transient light into the live object list.
        assertTrue(level.objects.stream().anyMatch(o -> o instanceof Torch torch && !torch.isRemoved()
                && Math.abs(torch.getX() - (HUSH_X + 864)) < .01f),
            "A restored warning gets a fresh transient light");

        warningResume.update(securedWarning.warningSeconds());
        warningResume.update(.4f);
        var midFall = warningResume.snapshot();
        assertTrue(midFall.fallSeconds() > 0f);
        toTheHealer(level);
        level.returnForCollection(player()); to(level, "forest-hush");
        var midFallResume = (com.jlogicsoftware.kimeria.entity.objects.FallingPlatform) roomOwner(level, 2011);
        assertEquals(midFall, midFallResume.snapshot(), "Mid-fall progress resumes without old torch state");
        assertFalse(level.objects.stream().anyMatch(o -> o instanceof Torch torch && !torch.isRemoved()
                && Math.abs(torch.getX() - (HUSH_X + 864)) < .01f),
            "A mid-fall restore does not recreate an obsolete warning light");
        level.resetCurrentRoom(player());
        var afterDeath = (com.jlogicsoftware.kimeria.entity.objects.FallingPlatform) roomOwner(level, 2011);
        assertEquals(midFall, afterDeath.snapshot(), "Death rolls back to the latest secured mid-fall baseline");

        for (int frame = 0; frame < 180 && !afterDeath.isRemoved(); frame++) afterDeath.update(1f / 60f);
        assertTrue(afterDeath.isRemoved());
        toTheHealer(level);
        level.returnForCollection(player()); to(level, "forest-hush");
        var removedResume = (com.jlogicsoftware.kimeria.entity.objects.FallingPlatform) roomOwner(level, 2011);
        assertTrue(removedResume.isRemoved());
        assertFalse(level.ground.fallingPlatforms.contains(removedResume), "Removed owner is pruned after restore");
    }

    @Test void aLevelWithNoCoinPriceSellsNoElixir() {
        Gdx.files = new FixtureFiles(new HeadlessFiles());
        coins.set(999);
        Level level = new Level(assets, game, player(), "healer-empty", Rectangle::new);
        collect(level, ItemType.BAT, ItemType.MUSHROOM);
        level.prepareHealer();
        assertTrue(artifacts.hasFullSet("healer-empty"));
        assertEquals(0, level.coinPrice());
        assertFalse(level.canBrew());
        assertFalse(level.brewElixir());
        assertEquals(999, coins.get());
    }

    @Test void fogIsAbsentFromGameplayButRetainedInTheMenu() throws Exception {
        Level level = forest();
        var ambience = Level.class.getDeclaredField("ambience"); ambience.setAccessible(true);
        assertFalse(((java.util.List<?>) ambience.get(level)).stream()
            .anyMatch(com.jlogicsoftware.kimeria.effects.FogEffect.class::isInstance));
        for (int room = 0; room < 5; room++) level.enterNextRoom(player());
        assertFalse(((java.util.List<?>) ambience.get(level)).stream()
            .anyMatch(com.jlogicsoftware.kimeria.effects.FogEffect.class::isInstance));
        var fog = com.jlogicsoftware.kimeria.ui.MenuBackdrop.class.getDeclaredField("fog"); fog.setAccessible(true);
        assertInstanceOf(com.jlogicsoftware.kimeria.effects.FogEffect.class,
            fog.get(new com.jlogicsoftware.kimeria.ui.MenuBackdrop()));
    }

}
