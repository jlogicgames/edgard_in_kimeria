package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.headless.HeadlessFiles;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.RoomObject;
import com.jlogicsoftware.kimeria.RoomSave;
import com.jlogicsoftware.kimeria.effects.Shaders;
import com.jlogicsoftware.kimeria.effects.SoftDot;
import com.jlogicsoftware.kimeria.entity.enemy.Enemy;
import com.jlogicsoftware.kimeria.entity.items.Collectable;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.OverlayFiles;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * A level that is a list of room maps (#977): what {@link LevelPlan} reads, what it refuses and in which words, and that a room plays as if it were
 * alone. The level {@code plan-1} is written into a folder laid over the assets: the rooms {@code near} (1000 px, with the decoy to the cave
 * {@code den}) and {@code end} (800 px, its exit ends the level), every one from x 0.
 */
class LevelPlanTest {
    private static final int FLOOR = 304, ROWS = 23, TILE = 16, NEAR = 1008, END = 800, DEN = 640;
    private static final String LIST = "# the level\nproperty coinPrice 7\n\nroom near\nroom end\n";
    private static final String MARKERS = "<objectgroup name=\"Rooms\">", SPAWNS = "<objectgroup name=\"SpawnPoints\">";

    @TempDir Path folder;
    private final HeadlessLevelHarness harness = new HeadlessLevelHarness();

    @BeforeEach void setUp() throws IOException {
        harness.setUp();
        Gdx.files = new OverlayFiles(Gdx.files, folder);
        write("plan-1.level", LIST);
        write("plan/backdrop.tmx", "<?xml version=\"1.0\"?><map width=\"40\" height=\"23\" tilewidth=\"16\" tileheight=\"16\"></map>");
        write("plan/near.tmx", room("near", "Room", NEAR, object(1, "", "Player", 32, 256, 48, 48) + object(4, "Coin", "Collectable", 200, 288, 16, 16),
            object(13, "den", "DecoyPortal", 500, 256, 32, 48) + object(14, "den", "DecoyStart", 440, 256, 0, 0)));
        write("plan/end.tmx", room("end", "Room", END, object(5, "Coin", "Collectable", 200, 288, 16, 16) + object(6, "Coin", "Collectable", 300, 288, 16, 16), ""));
        write("plan/den.tmx", room("den", "SideRoom", DEN, object(7, "Coin", "Collectable", 200, 288, 16, 16), object(15, "den", "ReturnPortal", 320, 256, 32, 48)));
    }

    @AfterEach void restoreGlobals() { Shaders.dispose(); SoftDot.dispose(); harness.restoreGlobals(); }

    private void write(String name, String text) throws IOException {
        Path file = folder.resolve("tiles").resolve(name);
        Files.createDirectories(file.getParent());
        Files.writeString(file, text);
    }

    private static String object(int id, String name, String type, int x, int y, int width, int height) {
        return "<object id=\"" + id + "\" name=\"" + name + "\" type=\"" + type + "\" x=\"" + x + "\" y=\"" + y + "\" width=\"" + width + "\" height=\"" + height + "\"/>";
    }

    /** A room's own map: a floor over its whole width, the entrance at x 64 and an exit 64 px before its right edge. */
    private static String room(String name, String kind, int width, String spawns, String markers) {
        int id = 100;
        return "<?xml version=\"1.0\"?><map width=\"" + width / TILE + "\" height=\"" + ROWS + "\" tilewidth=\"16\" tileheight=\"16\"><properties><property name=\"backdropx\" type=\"int\" value=\"" + width + "\"/></properties>"
            + MARKERS + object(id, name, kind, 0, 0, width, ROWS * TILE) + object(id + 1, name, "RoomStart", 64, 256, 0, 0) + object(id + 2, name, "RoomExit", width - 64, 256, 32, 48) + markers + "</objectgroup>"
            + SPAWNS + spawns + "</objectgroup><objectgroup name=\"Collisions\">" + object(id + 3, "", "", 0, FLOOR, width, 64) + "</objectgroup><objectgroup name=\"Hints\"></objectgroup></map>";
    }

    private LevelPlan plan() { return LevelPlan.load(harness.assets(), "plan-1"); }

    /** The message of the failed load. */
    private String refusal() { return assertThrows(IllegalArgumentException.class, this::plan).getMessage(); }

    @Test void theListGivesTheRoomsInPlayOrderTheCavesAfterThemAndTheLevelsProperties() {
        LevelPlan plan = plan();
        assertEquals(List.of("near", "end", "den"), plan.layout.rooms.stream().map(RoomLayout.Room::id).toList());
        assertEquals(2, plan.layout.linearCount);
        assertEquals(Map.of("coinPrice", "7"), plan.properties);
        assertEquals(NEAR, plan.rooms.get(0).backdropX(), 0f);
        assertNotSame(plan.rooms.get(0).map, plan.rooms.get(1).map);
        assertNotSame(plan.world, plan.rooms.get(0).map, "the distant layers are the world's");
    }

    @Test void theLastListedRoomsExitEndsTheLevel() {
        LevelPlan plan = plan();
        assertNull(plan.layout.rooms.get(1).exit(), "no way to a next room");
        assertEquals(new Rectangle(END - 64, 256, 32, 48), plan.rooms.get(1).levelEnd);
        assertEquals("Checkpoint", plan.rooms.get(1).layer("SpawnPoints").get(0).type);
        assertNull(plan.rooms.get(0).levelEnd);
        assertTrue(plan.rooms.get(0).layer("SpawnPoints").stream().noneMatch(o -> "Checkpoint".equals(o.type)));
    }

    @Test void aBadListNamesItsLine() throws IOException {
        write("plan-1.level", "room near\nrooms end\n");
        assertEquals("plan-1.level, line 2: expected 'property <name> <value>' or 'room <name>', got 'rooms end'", refusal());
        write("plan-1.level", "room near end\n");
        assertEquals("plan-1.level, line 1: expected 'property <name> <value>' or 'room <name>', got 'room near end'", refusal());
        write("plan-1.level", "property coinPrise 7\nroom near\n");
        assertEquals("plan-1.level, line 1: a level has no property coinPrise", refusal());
        write("plan-1.level", "room near\nroom near\n");
        assertEquals("plan-1.level, line 2: the room near is named twice", refusal());
        write("plan-1.level", "room far\n");
        assertEquals("plan-1.level, line 1: there is no map tiles/plan/far.tmx", refusal());
        write("plan-1.level", "# nothing\n");
        assertEquals("plan-1.level lists no room", refusal());
        write("plan-1.level", "");
        assertEquals("plan-1.level lists no room", refusal());
    }

    @Test void aMapHoldsTheOneRoomItIsNamedAfter() throws IOException {
        write("plan-1.level", "room near\nroom end\nroom den\n");
        assertEquals("plan-1.level, line 3: the room den is named twice", refusal(), "a cave is named by its portal, never by the list");
        write("plan-1.level", "room end\nroom den\n");
        assertEquals("plan-1.level, line 2: tiles/plan/den.tmx: A map needs one Room marker and no other, it holds the SideRoom den", refusal());
        write("plan-1.level", LIST);
        write("plan/end.tmx", room("near", "Room", END, "", ""));
        assertEquals("plan-1.level, line 5: tiles/plan/end.tmx holds the Room near, not end", refusal());
        write("plan/end.tmx", room("end", "Room", END, "", "").replace(MARKERS, "<objectgroup name=\"Other\">"));
        assertEquals("plan-1.level, line 5: tiles/plan/end.tmx: A map needs one Room marker, it holds none", refusal());
        Files.delete(folder.resolve("tiles/plan/den.tmx"));
        assertEquals("plan-1.level, line 4, the decoy portal in near: there is no map tiles/plan/den.tmx", refusal());
    }

    @Test void aBadPropertyNamesItsLine() throws IOException {
        for (String price : List.of("six", "-1", "6 7")) {
            write("plan-1.level", "room near\nproperty coinPrice " + price + "\n");
            assertEquals("plan-1.level, line 2: coinPrice is a number of coins, not '" + price + "'", refusal());
        }
        for (String price : List.of("five", "-1", "5 6")) { // the healer's fireballs (D304) are priced like the elixir
            write("plan-1.level", "room near\nproperty fireballPrice " + price + "\n");
            assertEquals("plan-1.level, line 2: fireballPrice is a number of coins, not '" + price + "'", refusal());
        }
        for (String answer : List.of("yes", "True", "ture")) {
            write("plan-1.level", "property healerBeforeBoss " + answer + "\nroom near\n");
            assertEquals("plan-1.level, line 1: healerBeforeBoss is true or false, not '" + answer + "'", refusal());
        }
        write("plan-1.level", "property ingredients BAT,MUSHROM\nroom near\n");
        assertEquals("plan-1.level, line 1: Unknown collectable: MUSHROM", refusal());
        write("plan-1.level", "property coinPrice 6\nroom near\nproperty coinPrice 7\n");
        assertEquals("plan-1.level, line 3: the property coinPrice is set twice", refusal());
    }

    @Test void aBrokenRoomIsNamedWithItsLineAndItsMap() throws IOException {
        String end = Files.readString(folder.resolve("tiles/plan/end.tmx")), den = Files.readString(folder.resolve("tiles/plan/den.tmx"));
        write("plan/end.tmx", end.replaceAll("<object [^>]*type=\"RoomStart\"[^>]*/>", ""));
        assertEquals("plan-1.level, line 5: tiles/plan/end.tmx: Expected one RoomStart for end", refusal());
        write("plan/end.tmx", end.replace("RoomStart", "RoomStrat"));
        assertEquals("plan-1.level, line 5: tiles/plan/end.tmx: Unknown room marker: RoomStrat", refusal());
        write("plan/end.tmx", end.replaceAll("<object [^>]*type=\"RoomExit\"[^>]*/>", ""));
        assertEquals("plan-1.level, line 5: tiles/plan/end.tmx: Expected one RoomExit for end", refusal());
        write("plan/end.tmx", end);
        for (String marker : List.of("RoomStart", "RoomExit", "ReturnPortal")) {
            write("plan/den.tmx", den.replaceAll("<object [^>]*type=\"" + marker + "\"[^>]*/>", ""));
            assertEquals("plan-1.level, line 4, the decoy portal in near: tiles/plan/den.tmx: Expected one " + marker + " for den", refusal());
        }
        write("plan/den.tmx", den.replace("x=\"200\"", "x=\"5000\""));
        assertEquals("Object outside its room: 'Coin' [7] at (5000, 288) in tiles/plan/den.tmx", refusal());
    }

    @Test void twoPortalsToOneCaveAreRefused() throws IOException {
        write("plan/end.tmx", room("end", "Room", END, "", object(16, "den", "DecoyPortal", 500, 256, 32, 48) + object(17, "den", "DecoyStart", 440, 256, 0, 0)));
        assertEquals("plan-1.level, line 5, the decoy portal in end: the room den is named twice", refusal());
    }

    @Test void anObjectIdIsUsedOnceInAMap() throws IOException {
        write("plan/end.tmx", room("end", "Room", END, object(5, "Coin", "Collectable", 200, 288, 16, 16) + object(5, "Coin", "Collectable", 300, 288, 16, 16), ""));
        assertEquals("plan-1.level, line 5: tiles/plan/end.tmx uses the object id 5 twice", refusal());
    }

    /** Ids are a map's own: the coin 4 and the mob 8 of one room are not the coin 4 and the mob 8 of the next (#977). */
    @Test void twoRoomsMayUseOneObjectIdAndNothingOfTheOneIsTakenInTheOther() throws IOException {
        String mob = object(8, "", "RedMob", 360, 272, 48, 32);
        write("plan/near.tmx", room("near", "Room", NEAR, object(1, "", "Player", 32, 256, 48, 48) + object(4, "Coin", "Collectable", 200, 288, 16, 16) + mob,
            object(13, "den", "DecoyPortal", 500, 256, 32, 48) + object(14, "den", "DecoyStart", 440, 256, 0, 0)));
        write("plan/end.tmx", room("end", "Room", END, object(4, "Coin", "Collectable", 200, 288, 16, 16) + mob, ""));
        Level level = harness.roomOf("plan-1", 0);
        for (var o : List.copyOf(level.objects)) {
            if (o instanceof Collectable coin) coin.collideWithPlayer();
            else if (o instanceof Enemy enemy) enemy.hitByFire();
        }
        level.enterNextRoom(new Player(harness.assets(), harness.game(), 0, 0));
        assertEquals(Set.of(new RoomObject("near", 4)), level.keptPickups());
        assertEquals(Set.of(new RoomObject("near", 8)), level.defeatedMonsters());
        assertEquals(1, coins(level), "end's own coin lies there");
        assertEquals(1, level.objects.stream().filter(Enemy.class::isInstance).count(), "end's own mob lives");
        assertEquals(1, level.finds().coinsFound());
        assertEquals(4 - 1, level.finds().coinsTotal(), "near, end and the den hold one each");
    }

    /** Continue gives back the pickups and the dead of the room they are from, not those with the same id in another room (#977). */
    @Test void continueMatchesPickupsAndKillsByRoomAndId() throws IOException {
        String same = object(4, "Coin", "Collectable", 200, 288, 16, 16) + object(8, "", "RedMob", 360, 272, 48, 32);
        for (String room : List.of("near", "mid", "end"))
            write("plan/" + room + ".tmx", room(room, "Room", room.equals("near") ? NEAR : END, same, ""));
        write("plan-1.level", "room near\nroom mid\nroom end\n");
        Level level = harness.roomOf("plan-1", 0);
        level.restore(new RoomSave("plan-1", "end", 1, 1, 0, 0, false, false, Set.of(new RoomObject("near", 4)), Set.of(new RoomObject("mid", 8)), List.of()), level.player);
        assertEquals(Set.of(new RoomObject("near", 4)), level.keptPickups());
        assertEquals(Set.of(new RoomObject("mid", 8)), level.defeatedMonsters());
        assertEquals(List.of(1L, 1L), List.of(coins(level), mobs(level)), "end's own coin and mob");
        for (int room = 0; room < 2; room++) {
            level.reloadAt(room == 0 ? "near" : "mid", new com.badlogic.gdx.math.Vector2(64, 256));
            assertEquals(List.of((long) room, 1L - room), List.of(coins(level), mobs(level)), level.currentRoomName());
        }
    }

    /** Room near with the coin 4, the mob 8 and the portal to the den; the hero takes the one, kills the other and goes through the den and back. */
    private Level backFromTheDen() throws IOException {
        write("plan/near.tmx", room("near", "Room", NEAR, object(4, "Coin", "Collectable", 200, 288, 16, 16) + object(8, "", "RedMob", 360, 272, 48, 32),
            object(13, "den", "DecoyPortal", 500, 256, 32, 48) + object(14, "den", "DecoyStart", 440, 256, 0, 0)));
        Level level = harness.roomOf("plan-1", 0);
        for (var o : List.copyOf(level.objects)) {
            if (o instanceof Collectable coin) coin.collideWithPlayer();
            else if (o instanceof Enemy<?> enemy) enemy.hitByFire();
        }
        level.rangedStock.restore(1); // two of the three fireballs he came with are gone
        stand(level, level.roomLayout.decoyIn(0).rect());
        next(level);
        assertTrue(level.rangedStock.refill());
        stand(level, level.roomLayout.rooms.get(2).exit());
        next(level);
        assertEquals("near", level.currentRoomName());
        assertEquals(List.of(0L, 0L), List.of(coins(level), mobs(level)), "the room as he left it");
        return level;
    }

    private void next(Level level) {
        level.beginLeaving();
        level.enterNextRoom(new Player(harness.assets(), harness.game(), 0, 0));
    }

    @Test void whatTheHeroHadInTheLongRoomIsSecuredWhenHeGoesOnAfterATrip() throws IOException {
        Level level = backFromTheDen();
        stand(level, level.roomLayout.rooms.get(0).exit());
        next(level);
        assertEquals("end", level.currentRoomName());
        assertEquals(Set.of(new RoomObject("near", 4)), level.keptPickups());
        assertEquals(Set.of(new RoomObject("near", 8)), level.defeatedMonsters());
    }

    @Test void aDeathAfterATripTakesBackWhatWasNotSecured() throws IOException {
        Level level = backFromTheDen();
        assertEquals(3, level.roomStartAmmo(), "what the room started with and the charge of the den, never more than the hero can hold");
        level.resetCurrentRoom(new Player(harness.assets(), harness.game(), 0, 0));
        assertEquals(List.of(1L, 1L), List.of(coins(level), mobs(level)));
        assertEquals(3, level.rangedStock.count());
    }

    /** A return gives back the living monster itself; a death makes a new one. */
    @Test void aReturnKeepsTheLivingMonsterAndADeathMakesANewOne() throws IOException {
        Level level = backFromTheDen();
        level.resetCurrentRoom(new Player(harness.assets(), harness.game(), 0, 0));
        Enemy<?> mob = mob(level);
        stand(level, level.roomLayout.decoyIn(0).rect());
        next(level);
        stand(level, level.roomLayout.rooms.get(2).exit());
        next(level);
        assertSame(mob, mob(level));
        level.memory.secure(level.player);
        level.resetCurrentRoom(new Player(harness.assets(), harness.game(), 0, 0));
        assertNotSame(mob, mob(level));
    }

    /** The hero falls past a ladder's top on to it, never through to the platform under it: the first support of the list wins. */
    @Test void aLaddersTopIsTheFirstSupportOfItsRoom() {
        Level level = harness.roomOf("forest-0", 1);
        assertSame(level.ground.ladders.get(0).topSupport(), level.ground.collisionBlocks.get(0));
    }

    private static Enemy<?> mob(Level level) {
        return level.objects.stream().filter(Enemy.class::isInstance).map(o -> (Enemy<?>) o).findFirst().orElseThrow();
    }

    private static long mobs(Level level) { return level.objects.stream().filter(Enemy.class::isInstance).count(); }

    @Test void theLevelCountsTheCoinsOfEveryRoomAndCave() {
        LevelFacts facts = LevelFacts.load(harness.assets(), "plan-1");
        assertEquals(Set.of(new RoomObject("near", 4), new RoomObject("end", 5), new RoomObject("end", 6), new RoomObject("den", 7)), facts.coins);
        assertEquals(Map.of("near", 2, "end", 2), facts.untakenCoinRooms(Set.of()), "the cave's coin is found through its portal's room");
        assertEquals(4, harness.roomOf("plan-1", 1).finds().coinsTotal());
    }

    @Test void aLevelWithoutAListIsNoLevel() throws IOException {
        write("alone.tmx", room("alone", "Room", END, "", ""));
        Gdx.files = new OverlayFiles(new HeadlessFiles(), folder);
        assertEquals("There is no level tiles/alone.level", assertThrows(IllegalArgumentException.class, () -> LevelPlan.load(harness.assets(), "alone")).getMessage());
    }

    @Test void aWorldWithoutItsBackdropFailsTheLoad() throws IOException {
        Files.delete(folder.resolve("tiles/plan/backdrop.tmx"));
        Gdx.files = new OverlayFiles(new HeadlessFiles(), folder);
        assertThrows(RuntimeException.class, this::plan);
    }

    /** Every room starts at x 0, so the rooms lie over each other: what stands in one must not be seen, met or picked up in another. */
    @Test void aRoomKnowsNothingOfTheOthers() {
        Level level = harness.roomOf("plan-1", 0);
        long own = coins(level);
        assertEquals(1, own);
        assertEquals(64, level.roomLayout.rooms.get(0).entrance().x, 0f);
        level.enterNextRoom(new Player(harness.assets(), harness.game(), 0, 0));
        assertEquals("end", level.currentRoomName());
        assertEquals(2, coins(level), "only the room's own coins");
        assertEquals(64, level.player.position.x, 0f, "at this room's entrance");
        assertEquals(END, level.map().widthPx());
        assertEquals(new Rectangle(0, 0, END, ROWS * TILE), level.ground.bounds());
    }

    private static long coins(Level level) {
        return level.objects.stream().filter(Collectable.class::isInstance).count();
    }

    /** Two rooms' zones cover the same x: only the room the hero is in speaks. */
    @Test void aRoomsHintIsSilentInTheOthers() throws IOException {
        String hints = "<objectgroup name=\"Hints\">", zone = "<object id=\"30\" name=\"zone\" type=\"Hint\" x=\"0\" y=\"0\" width=\"400\" height=\"368\"><properties><property name=\"message\" value=\"HINT_LEVER_BOTH\"/></properties></object>";
        write("plan/near.tmx", Files.readString(folder.resolve("tiles/plan/near.tmx")).replace(hints, hints + zone));
        Level first = harness.roomOf("plan-1", 0);
        assertEquals("HINT_LEVER_BOTH", first.hints().message(first.player).message().name());
        Level end = harness.roomOf("plan-1", 1);
        assertEquals(0, end.hints().zones().size());
        assertNull(end.hints().message(end.player));
    }

    @Test void aFallOutOfTheRoomKills() {
        Level level = harness.roomOf("plan-1", 1);
        for (int i = 0; i < 5; i++) level.update(HeadlessLevelHarness.STEP);
        assertTrue(level.player.canLeaveRoom(), "alive on the floor");
        level.player.position.y = ROWS * TILE + 8;
        level.update(HeadlessLevelHarness.STEP);
        assertFalse(level.player.canLeaveRoom(), "a strip lies under every room; no map has to place one");
    }

    @Test void aCaveLoadsWithItsOwnRockAndIsRefusedWithoutIt() throws IOException {
        String bare = room("den", "SideRoom", DEN, "", object(15, "den", "ReturnPortal", 320, 256, 32, 48))
            .replaceFirst("(type=\"SideRoom\"[^>]*)/>", "$1><properties><property name=\"cave\" type=\"bool\" value=\"true\"/></properties></object>");
        write("plan/den.tmx", bare);
        assertTrue(refusal().startsWith("The cave room den has no rock layer"), refusal());
        write("plan/den.tmx", bare.replace(MARKERS, "<layer name=\"cave\" width=\"2\" height=\"1\"><properties><property name=\"cave\" value=\"true\"/><property name=\"scenery\" value=\"true\"/></properties>"
            + "<data encoding=\"csv\">0,0</data></layer>" + MARKERS));
        assertTrue(plan().layout.rooms.get(2).cave());
    }

    @Test void theDecoyLeadsToTheCavesOwnMapAndBack() {
        Level level = harness.roomOf("plan-1", 0);
        stand(level, level.roomLayout.decoyIn(0).rect());
        assertTrue(level.atDecoy());
        level.beginLeaving();
        level.enterNextRoom(new Player(harness.assets(), harness.game(), 0, 0));
        assertEquals("den", level.currentRoomName());
        assertEquals(DEN, level.map().widthPx());
        stand(level, level.roomLayout.rooms.get(2).exit());
        level.beginLeaving();
        level.enterNextRoom(new Player(harness.assets(), harness.game(), 0, 0));
        assertEquals("near", level.currentRoomName());
        assertEquals(440, level.player.position.x, 0f);
        assertEquals(NEAR, level.map().widthPx());
    }

    private static void stand(Level level, Rectangle r) {
        level.player.position.set(r.x + r.width / 2 - Player.BODY_OFFSET_X - Player.BODY_WIDTH / 2f, r.y + r.height / 2 - Player.BODY_OFFSET_Y - Player.BODY_HEIGHT / 2f);
    }
}
