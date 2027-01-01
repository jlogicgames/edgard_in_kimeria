package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Files;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.OverlayFiles;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.IOException;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.params.provider.Arguments.arguments;

/**
 * Every load check is really called, for every room (#977). Each case puts one thing that only its own check refuses into the second of three rooms, which
 * the level never spawns on load, and expects the load to fail with that check's reason: a check that {@link RoomChecks} no longer calls lets the map load.
 * The rules behind the reasons have their own tests beside each trap and monster.
 */
class RoomChecksTest {
    /** The top of every room's floor. */
    private static final int FLOOR = 320;
    private static final String LIST = "room entry\nroom tested\nroom last\n", LAST_LIST = "room entry\nroom tested\n";
    private static final String EXIT = object(106, "tested", "RoomExit", 880, 272, 32, 48);

    /**
     * Three rooms (entry 320 px, tested 960 px, last 320 px wide) and the side room of the tested room's decoy. The tested room: entrance at 32, its start
     * at 700, decoy at 800, exit at 880, a wall over 0 to 16.
     */
    private static final Map<String, String> MAPS = Map.of(
        "entry", room("Room", "entry", 320, 32, object(103, "entry", "RoomExit", 272, 272, 32, 48), object(1, "", "Player", 32, 272, 48, 48), ""),
        "tested", room("Room", "tested", 960, 32, EXIT + object(113, "side", "DecoyPortal", 800, 272, 32, 48) + object(114, "side", "DecoyStart", 700, 272, 0, 0), "",
            object(15, "", "Wall", 0, 0, 16, 320)),
        "last", room("Room", "last", 320, 32, object(109, "last", "RoomExit", 272, 272, 32, 48), "", ""),
        "side", room("SideRoom", "side", 640, 100, object(111, "side", "RoomExit", 560, 272, 32, 48) + object(112, "side", "ReturnPortal", 16, 272, 32, 48), "", ""));

    private static String room(String kind, String name, int width, int start, String markers, String spawns, String solids) {
        return "<?xml version=\"1.0\"?><map width=\"" + width / 16 + "\" height=\"23\" tilewidth=\"16\" tileheight=\"16\"><objectgroup name=\"Rooms\">"
            + object(101, name, kind, 0, 0, width, 368) + object(102, name, "RoomStart", start, 272, 0, 0) + markers
            + "</objectgroup><objectgroup name=\"SpawnPoints\">" + spawns + "</objectgroup><objectgroup name=\"Collisions\">" + object(11, "", "", 0, FLOOR, width, 48) + solids
            + "</objectgroup><objectgroup name=\"Hints\"></objectgroup></map>";
    }

    @TempDir Path directory;
    private final HeadlessLevelHarness harness = new HeadlessLevelHarness();

    @BeforeEach void setUp() { harness.setUp(); }
    @AfterEach void restoreGlobals() { harness.restoreGlobals(); }

    /** The level {@code checked} of {@link #MAPS}, or of the maps and the list that {@code changed} gives in their place. */
    private Level load(Map<String, String> changed) throws IOException { return load(harness, directory, changed); }

    /** For {@link RoomFillTest} too, which fills the same rooms with what passes the checks. */
    static Level load(HeadlessLevelHarness harness, Path directory, Map<String, String> changed) throws IOException {
        Path folder = directory.resolve("tiles/checked");
        java.nio.file.Files.createDirectories(folder);
        java.nio.file.Files.writeString(directory.resolve("tiles/checked.level"), changed.getOrDefault("list", LIST));
        for (String room : MAPS.keySet()) java.nio.file.Files.writeString(folder.resolve(room + ".tmx"), changed.getOrDefault(room, MAPS.get(room)));
        Files real = Gdx.files;
        Gdx.files = new OverlayFiles(real, directory);
        try {
            return new Level(harness.assets(), harness.game(), new Player(harness.assets(), harness.game(), 0, 0), "checked", Rectangle::new);
        } finally {
            Gdx.files = real;
        }
    }

    static String object(int id, String name, String type, int x, int y, int width, int height, String... properties) {
        StringBuilder xml = new StringBuilder("<object id=\"" + id + "\" name=\"" + name + "\" type=\"" + type + "\" x=\"" + x + "\" y=\"" + y
            + "\" width=\"" + width + "\" height=\"" + height + "\"><properties>");
        for (int i = 0; i < properties.length; i += 2) xml.append("<property name=\"").append(properties[i]).append("\" value=\"").append(properties[i + 1]).append("\"/>");
        return xml + "</properties></object>";
    }

    /** An object a case adds; {@code properties} are name, value pairs. */
    static String object(int id, String type, int x, int y, int width, int height, String... properties) {
        return object(id, "n" + id, type, x, y, width, height, properties);
    }

    /** The map of {@code room} with {@code objects} added to the group {@code layer}. */
    private static Map<String, String> withIn(String room, String layer, String... objects) {
        return Map.of(room, MAPS.get(room).replace("<objectgroup name=\"" + layer + "\">", "<objectgroup name=\"" + layer + "\">" + String.join("", objects)));
    }

    static Map<String, String> with(String layer, String... objects) { return withIn("tested", layer, objects); }

    /** The map of {@code room} with {@code from}, which stands in it once, replaced. */
    private static Map<String, String> changed(String room, String from, String to) {
        assertEquals(2, MAPS.get(room).split(java.util.regex.Pattern.quote(from), -1).length, from);
        return Map.of(room, MAPS.get(room).replace(from, to));
    }

    /** The tested room with an object in each of two groups. */
    private static Map<String, String> with2(String layer, String object, String other, String second) {
        return Map.of("tested", with(layer, object).get("tested").replace("<objectgroup name=\"" + other + "\">", "<objectgroup name=\"" + other + "\">" + second));
    }

    private static Arguments spawn(String check, String reason, String... objects) { return arguments(check, with("SpawnPoints", objects), reason); }

    /** Under a ceiling, its centre 16 px from the lip of a falling stone. */
    private static Arguments stalactiteByAStoneLip() {
        String spawns = object(2, "FallingStone", 404, 48, 16, 16, "zoneX", "388", "zoneY", "272", "zoneWidth", "32", "zoneHeight", "32")
            + object(3, "DripStalactite", 388, 48, 16, 24);
        String map = with("SpawnPoints", spawns).get("tested").replace("<objectgroup name=\"Collisions\">",
            "<objectgroup name=\"Collisions\">" + object(12, "", "", 0, 0, 960, 48));
        return arguments("stalactite by a stone lip", Map.of("tested", map), "px of the stone lip");
    }

    /** The same with the tested room the last of the level: its exit, at 480 here, is the checkpoint. */
    private static Arguments spawnAtTheEnd(String check, String reason, String... objects) {
        String map = with("SpawnPoints", objects).get("tested").replace(EXIT, object(106, "tested", "RoomExit", 480, 272, 32, 48));
        return arguments(check, Map.of("tested", map, "list", LAST_LIST), reason);
    }

    /** The check, the map only it refuses, and its reason. */
    static Stream<Arguments> brokenMaps() {
        return Stream.of(
            // the traps, each in the air, without its floor or of a wrong shape
            spawn("falling branch", "needs property zoneX", object(2, "FallingBranch", 240, 100, 32, 16)),
            spawn("a rotten bough of no tree", "needs property trunk", object(2, "FallingStone", 240, 150, 32, 16, "zoneX", "240", "zoneY", "280", "zoneWidth", "32", "zoneHeight", "40", "skin", "bough")),
            spawn("a stone with a tree", "only a bough has a trunk", object(2, "FallingStone", 240, 0, 16, 16, "zoneX", "240", "zoneY", "280", "zoneWidth", "32", "zoneHeight", "40", "trunk", "left")),
            spawn("a rotten bough in a jump's reach", "out of a full jump's reach", object(2, "FallingStone", 240, 200, 32, 16, "zoneX", "240", "zoneY", "280", "zoneWidth", "32", "zoneHeight", "40", "skin", "bough", "trunk", "left")),
            spawn("falling stone", "needs property zoneX", object(2, "FallingStone", 240, 0, 32, 32)),
            spawn("thorn root", "must stand on open floor", object(2, "ThornRoot", 240, 200, 16, 24)),
            spawn("thorn tuft", "must stand on open floor", object(2, "ThornTuft", 240, 200, 16, 16)),
            spawn("explosive stump", "must stand on open floor", object(2, "ExplosiveStump", 240, 200, 16, 16)),
            spawn("explosive root", "must stand on open floor", object(2, "ExplosiveRoot", 240, 200, 16, 24)),
            spawn("honey fungus", "must stand on open floor", object(2, "HoneyFungus", 240, 200, 24, 16)),
            spawn("false honey fungus", "must stand on open floor", object(2, "FalseHoneyFungus", 240, 200, 24, 16)),
            spawn("rotten branch", "needs positive bounds", object(2, "FallingPlatform", 240, 200, 0, 16, "skin", "branch")),
            spawn("deadfall", "must be the bough's own", object(2, "Deadfall", 240, 200, 64, 24)),
            spawn("bramble", "is not against a solid face", object(2, "Bramble", 240, 296, 64, 24, "root", "left")),
            spawn("puffball", "Puffball", object(2, "Puffball", 240, 304, 16, 16, "period", "0.1")),
            spawn("thorn vine", "is outside", object(2, "ThornVine", 240, 200, 24, 40, "amplitude", "5")),
            spawn("hanging hive", "its band is", object(2, "HangingHive", 240, 280, 24, 32)),
            spawn("ember fissure", "needs a solid floor", object(2, "EmberFissure", 240, 250, 16, 12)),
            spawn("lance root", "needs a solid floor", object(2, "LanceRoot", 240, 250, 16, 12)),
            spawn("leg-hold", "needs a floor whose top", object(2, "LegHold", 240, 200, 32, 16)),
            spawn("rolling trunk", "needs solid floor", object(2, "RollingTrunk", 600, 200, 48, 48, "trigger", "424")),
            spawn("snare", "needs a floor whose top", object(2, "Snare", 240, 200, 24, 6, "bend", "left")),
            spawn("bramble chase", "must fill its room's left end", object(2, "BrambleChase", 240, 0, 56, 368, "start", "700")),
            // the monsters and the boss
            spawn("red mob", "has no floor under its feet where it starts", object(2, "RedMob", 240, 200, 48, 32)),
            spawn("yellow mob", "has no floor under its feet where it starts", object(2, "YellowMob", 240, 200, 48, 32)),
            arguments("a mob behind a block it cannot hop", with2("Collisions", object(12, "", "", 208, 288, 16, 32),
                "SpawnPoints", object(2, "YellowMob", 240, 288, 48, 32, "offNeg", "3")), "higher than the 16 px it can hop"),
            spawn("beetle", "must crawl on floor without gaps", object(2, "Beetle", 240, 200, 24, 16)),
            spawn("flying beetle", "above the surface", object(2, "FlyingBeetle", 240, 120, 40, 32)),
            spawn("mosquito swarm", "flies above the camera's view of its room", object(2, "MosquitoSwarm", 240, 0, 22, 18)),
            spawn("spider", "must crawl on floor without gaps", object(2, "Spider", 240, 200, 32, 16)),
            spawn("snail", "must crawl on floor without gaps", object(2, "Snail", 240, 200, 24, 16)),
            spawn("a frog with no route", "needs a polyline", object(2, "Frog", 240, FLOOR, 0, 0)),
            spawn("a leech with no post", "stands on no Hummock", object(2, "Leech", 240, 288, 16, 8)),
            spawn("a leech's phase", "from 0 to less than 1", object(2, "Leech", 240, 288, 16, 8, "phase", "1")),
            spawn("hedgehog", "must shuffle on floor without gaps", object(2, "Hedgehog", 240, 200, 24, 16)),
            spawn("magpie", "needs a trunk property", object(2, "Magpie", 640, 136, 32, 24)),
            spawn("magpie's perch", "has a perch property", object(2, "Magpie", 640, 136, 32, 24, "trunk", "left", "perch", "rock")),
            spawn("stalactite", "needs a flat solid ceiling", object(2, "DripStalactite", 640, 48, 16, 24)),
            stalactiteByAStoneLip(),
            spawn("wolf", "needs a range of at least", object(2, "Wolf", 640, 296, 48, 24)),
            spawn("owl", "needs a trunk property", object(2, "Owl", 640, 64, 32, 32)),
            spawn("crystal", "watches only in a cave", object(2, "Crystal", 640, 64, 32, 32)),
            spawnAtTheEnd("boss", "summon place", object(2, "Boss", 480, 288, 48, 32), object(4, "BossLift", 0, 40, 960, 16)),
            // what used to fail only when the room was entered
            spawn("a lever with neither name nor target", "needs a name or a target", object(2, "", "Trigger", 240, 304, 16, 16), object(4, "", "Actionable", 400, 208, 16, 112, "type", "Wall")),
            spawn("the same beside a torch of the scenery", "needs a name or a target", object(2, "", "Trigger", 240, 304, 16, 16),
                object(4, "", "Actionable", 400, 208, 16, 112, "type", "Wall"), object(5, "", "Torch", 300, 288, 16, 16)),
            spawn("a page without its number", "needs the property page, 1 to 10", object(2, "Page", "Collectable", 240, 288, 16, 16)),
            spawn("a page past the last", "needs the property page, 1 to 10", object(2, "Page", "Collectable", 240, 288, 16, 16, "page", "11")),
            spawn("an unknown collectable", "Unknown collectable: Coyn", object(2, "Coyn", "Collectable", 240, 288, 16, 16)),
            spawn("decor of no kind", "Decor 'n2' [2]", object(2, "Decor", 240, 288, 32, 32, "kind", "bosh")),
            spawn("a vine of no size", "HangingVine 'n2' [2]", object(2, "HangingVine", 240, 0, 16, 0)),
            spawn("a falling platform's skin", "FallingPlatform 'n2' [2] at (240, 200): Unknown FallingPlatform skin 'bark'", object(2, "FallingPlatform", 240, 200, 48, 16, "skin", "bark")),
            spawn("a hummock too low over its water", "needs its top between 8 and 40 px over the water", object(2, "Hummock", 240, 288, 48, 16, "water", "8")),
            spawn("a narrow hummock", "is 48 px wide", object(2, "Hummock", 240, 288, 32, 16, "water", "32")),
            spawn("a trigger's skin", "unknown skin 'rose'", object(2, "Trigger", 200, 296, 16, 24, "skin", "rose", "target", "4"), object(4, "", "Actionable", 400, 208, 16, 112, "type", "Wall")),
            spawn("a flower for a ladder", "a flower wakes a sunken log or a wall", object(2, "Trigger", 200, 296, 16, 24, "skin", "flower", "target", "4"), object(4, "Ladder", 400, 208, 16, 112)),
            spawn("a flower for a thrown stone", "answers the hero's hand only", object(2, "Trigger", 200, 296, 16, 24, "skin", "flower", "target", "4", "throwActivated", "true"), object(4, "", "Actionable", 400, 208, 16, 112, "type", "Wall")),
            spawn("a log that no flower wakes", "no fern flower of its room wakes it", object(4, "Escalator", 240, 304, 64, 16, "skin", "sunken", "running", "false"), object(8, "", "BlackWater", 240, 320, 160, 48)),
            spawn("a log on a lever", "no fern flower of its room wakes it", object(4, "Escalator", 240, 304, 64, 16, "skin", "sunken", "running", "false"),
                object(2, "Trigger", 200, 304, 16, 16, "target", "4"), object(8, "", "BlackWater", 240, 320, 160, 48)),
            spawn("a log awake from the start", "needs running = false", object(4, "Escalator", 240, 304, 64, 16, "skin", "sunken"), object(2, "Trigger", 200, 296, 16, 24, "skin", "flower", "target", "4"), object(8, "", "BlackWater", 240, 320, 160, 48)),
            spawn("a short log", "is 64 x 16 px", object(4, "Escalator", 240, 304, 48, 16, "skin", "sunken", "running", "false"), object(2, "Trigger", 200, 296, 16, 24, "skin", "flower", "target", "4"), object(8, "", "BlackWater", 240, 320, 160, 48)),
            spawn("a log that leaves its water", "on the surface of one BlackWater all its way", object(4, "Escalator", 240, 304, 64, 16, "skin", "sunken", "running", "false", "offPos", "5"), object(2, "Trigger", 200, 296, 16, 24, "skin", "flower", "target", "4"), object(8, "", "BlackWater", 240, 320, 160, 48)),
            spawn("black water off its tiles", "is laid in tiles of 16 px", object(2, "BlackWater", 240, 320, 40, 48)),
            spawn("rising water on no clay", "no dry bank ends at its bankEnd 480", object(2, "RisingWater", 16, 352, 928, 16, "marks", "336", "bankEnd", "480", "plugX", "200", "plugY", "200")),
            spawn("a mirrored log", "mirror applies to the branch skin only", object(2, "FallingPlatform", 240, 200, 48, 16, "mirror", "true")),
            arguments("a platform's skin", with("Collisions", object(2, "Platform", 240, 200, 48, 16, "skin", "log")), "Unknown Platform skin 'log'"),
            spawn("a ladder of half a frame", "Ladder must be one frame wide", object(2, "Ladder", 240, 208, 16, 100)),
            spawn("an actionable of no kind", "its property type is Torch or Wall, not ''", object(2, "Actionable", 240, 208, 16, 112)),
            spawn("a platform parked in the floor", "runs into the solid", object(2, "Escalator", 240, FLOOR, 64, 16)),
            arguments("a platform whose way ends in a block", with2("Collisions", object(12, "", "", 400, 200, 32, 32),
                "SpawnPoints", object(2, "Escalator", 240, 208, 64, 16, "offPos", "3.5")), "runs into the solid"),
            spawn("a lift whose way ends in the floor", "runs into the solid", object(2, "Escalator", 240, 208, 32, 16, "isVertical", "true", "offPos", "3.5")),
            // the levers, ladders, doors and zones
            spawn("a lever's name on two", "2 mechanisms of its room have its name", object(2, "door", "Trigger", 240, 304, 16, 16),
                object(4, "door", "Actionable", 400, 208, 16, 112, "type", "Wall"), object(5, "door", "Actionable", 500, 288, 16, 16, "type", "Torch")),
            spawn("a lever's name on two lifts", "2 mechanisms of its room have its name", object(2, "lift", "Trigger", 240, 304, 16, 16),
                object(4, "lift", "Escalator", 400, 208, 48, 16), object(5, "lift", "Escalator", 500, 208, 48, 16)),
            spawn("a lever's target", "is no mechanism of its room", object(2, "Trigger", 240, 304, 16, 16, "target", "999")),
            spawn("a lever's name", "no mechanism of its room has its name", object(2, "Trigger", 240, 304, 16, 16)),
            spawn("ladder clearance", "(D126)", object(2, "Ladder", 240, 208, 16, 112), object(4, "Stone", 270, 308, 12, 12)),
            arguments("gated exit", changed("tested", EXIT, object(106, "tested", "RoomExit", 880, 272, 32, 48, "dormant", "true")), "needs exactly one Trigger"),
            arguments("decoy start", changed("tested", "type=\"DecoyStart\" x=\"700\"", "type=\"DecoyStart\" x=\"790\""), "from the decoy"),
            arguments("return portal", changed("side", "type=\"ReturnPortal\" x=\"16\"", "type=\"ReturnPortal\" x=\"100\""), "from its return portal"),
            arguments("hint zone", with("Hints", object(2, "Hint", -100, 0, 640, 320, "controls", "true")), "Hint crosses a room boundary"),
            arguments("a zone of another type", with("Hints", object(2, "Decor", 240, 200, 64, 64)), "holds only Hint objects"),
            arguments("a flat hint zone", with("Hints", object(2, "Hint", 240, 200, 64, 0, "controls", "true")), "Hint needs positive bounds"),
            arguments("an empty hint", with("Hints", object(2, "Hint", 240, 200, 64, 64)), "Hint needs a message, controls or a coach step"),
            arguments("a touch hint alone", with("Hints", object(2, "Hint", 240, 200, 64, 64, "controls", "true", "touchMessage", "X")), "touchMessage needs a message"),
            arguments("an object outside the rooms", with("SpawnPoints", object(2, "Bat", 240, -200, 16, 16)), "outside its room"),
            arguments("a solid outside the rooms", with("Collisions", object(2, "Wall", 240, -200, 16, 16)), "outside its room"),
            arguments("a hint outside the rooms", with("Hints", object(2, "Hint", 240, -200, 16, 16, "controls", "true")), "outside its room"),
            // what no room map holds
            spawn("a mistyped object", "unknown object type", object(2, "Betle", 240, 304, 24, 16)),
            arguments("a mistyped solid", with("Collisions", object(2, "Wal", 240, 200, 16, 16)), "unknown collision type"),
            spawn("a deadline of its own", "unknown object type", object(2, "Deadline", 0, 352, 960, 16)),
            spawn("a checkpoint of its own", "the exit of the last room ends the level", object(2, "Checkpoint", 480, 288, 16, 32)),
            spawn("a boss before the last room", "is not the last of its level", object(2, "Boss", 480, 288, 48, 32)),
            // the steps inside the checks that build their trap first
            spawn("bramble over the entrance", "its danger area covers the room entrance", object(2, "Bramble", 16, 296, 64, 24, "root", "left")),
            spawn("puffball at the room's edge", "its danger area leaves the room", object(2, "Puffball", 944, 304, 16, 16)),
            spawnAtTheEnd("puffball over the checkpoint", "its danger area covers the room checkpoint", object(2, "Puffball", 480, 304, 16, 16)),
            spawn("vine over the exit", "its danger area covers the room exit", object(2, "ThornVine", 880, 252, 24, 40)),
            spawn("a lift under the hive", "stands in its stinger band", object(2, "HangingHive", 240, 200, 24, 32), object(4, "Escalator", 230, 290, 48, 16)),
            spawnAtTheEnd("hive over the checkpoint", "its danger area covers the room checkpoint", object(2, "HangingHive", 476, 200, 24, 32)),
            spawn("a lift in the jet", "stands in its jet", object(2, "EmberFissure", 240, 316, 16, 12), object(4, "Escalator", 230, 270, 48, 16)),
            arguments("fissure under a cave's way back", withIn("side", "SpawnPoints", object(2, "EmberFissure", 24, 316, 16, 12)), "its danger area covers the room return portal"),
            spawnAtTheEnd("fissure under the checkpoint", "its danger area covers the room checkpoint", object(2, "EmberFissure", 480, 316, 16, 12)),
            spawnAtTheEnd("leg-hold under the checkpoint", "its danger area covers the room checkpoint", object(2, "LegHold", 472, 304, 32, 16)),
            spawnAtTheEnd("snare under the checkpoint", "its loop covers the room checkpoint", object(2, "Snare", 476, 314, 24, 6, "bend", "left")));
    }

    @Test void theMapTheCasesBreakLoads() throws IOException {
        Level level = load(Map.of());
        assertEquals(List.of("entry", "tested", "last", "side"), level.roomLayout.rooms.stream().map(RoomLayout.Room::id).toList());
        assertEquals(FLOOR, level.map().layer("Collisions").get(0).y);
    }

    /** D331: to touch a solid is no fault: a belt from lip to lip of a pit, a lift that comes down onto the floor. */
    @Test void aPlatformThatOnlyTouchesASolidLoads() throws IOException {
        load(with2("Collisions", object(12, "", "", 416, 200, 32, 32), "SpawnPoints", object(2, "Escalator", 240, 208, 64, 16, "offPos", "3.5")));
        load(with("SpawnPoints", object(2, "Escalator", 240, 208, 32, 16, "isVertical", "true", "offPos", "3")));
    }

    /** The tested room's floor in two banks 80 px apart, the right one at {@code rightTop}, with {@code between} in the gap and a swarm whose line crosses it. */
    private static Map<String, String> swarmOverAGap(int rightTop, int swarmY, String between, String spawns) {
        String floor = object(11, "", "", 0, FLOOR, 960, 48), swarm = object(2, "MosquitoSwarm", 309, swarmY, 22, 18, "offNeg", "4", "offPos", "4");
        String map = with("SpawnPoints", swarm + spawns).get("tested");
        assertEquals(2, map.split(java.util.regex.Pattern.quote(floor), -1).length);
        return Map.of("tested", map.replace(floor, object(11, "", "", 0, FLOOR, 300, 48) + object(16, "", "", 380, rightTop, 580, 48) + between));
    }

    /** The Swamp: open water between level banks and the mire are ways past a swarm; a bare gap is not, nor is water between banks of two heights. */
    @Test void aSwarmFliesOverOpenWaterAndMire() throws IOException {
        String water = object(3, "BlackWater", 300, 336, 80, 32), mire = object(17, "QuickSand", 300, FLOOR, 80, 48);
        load(swarmOverAGap(FLOOR, 266, "", water));
        load(swarmOverAGap(FLOOR, 266, mire, ""));
        for (Map<String, String> refused : List.of(swarmOverAGap(FLOOR, 266, "", ""), swarmOverAGap(FLOOR - 16, 266, "", water)))
            assertTrue(assertThrows(IllegalArgumentException.class, () -> load(refused)).getMessage().contains("needs a floor under x 300"));
        assertTrue(assertThrows(IllegalArgumentException.class, () -> load(swarmOverAGap(FLOOR, 284, "", water))).getMessage().contains("leaves no way past"));
    }

    /** A type cannot be in {@link Spawner#TYPES} without a check; one that has a check has a map here that the check refuses. */
    @Test void everyCheckedTypeHasABrokenMap() {
        Set<String> broken = new HashSet<>();
        brokenMaps().forEach(c -> {
            String map = ((Map<?, ?>) c.get()[1]).values().toString();
            for (String type : Spawner.TYPES.keySet()) if (map.contains("type=\"" + type + "\"")) broken.add(type);
        });
        Spawner.TYPES.forEach((type, t) -> assertTrue(t.check() == Spawner.NOTHING || broken.contains(type), type));
    }

    @Test void aTypeNeedsACheckAndAMaker() {
        assertThrows(NullPointerException.class, () -> new Spawner.Type(null, (spawner, o) -> { }, (spawner, o) -> { }));
        assertThrows(NullPointerException.class, () -> new Spawner.Type(Spawner.NOTHING, null, (spawner, o) -> { }));
        assertThrows(NullPointerException.class, () -> new Spawner.Type(Spawner.NOTHING, (spawner, o) -> { }, null));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("brokenMaps")
    void aBrokenRoomFailsTheLoadBeforeTheHeroReachesIt(String check, Map<String, String> map, String reason) {
        RuntimeException refused = assertThrows(RuntimeException.class, () -> load(map), check);
        assertTrue(String.valueOf(refused.getMessage()).contains(reason), check + ": " + refused);
    }

    private static final String BURROW_CAVE = "tiles/forest/forest-burrow-cave.tmx";
    private static final String STEP = "<object id=\"9713\" name=\"cave-ceiling\" x=\"480\" y=\"48\" width=\"240\" height=\"80\"/>";
    private static final String STONE_OVER_B = "<object id=\"9742\" name=\"Falling Stone\" type=\"FallingStone\" x=\"520\" y=\"144\"";

    /** The real forest-2 with the burrow cave's map replaced by {@code cave}, which is laid over the assets and never written to them. */
    private Level forestTwoWithTheCave(String cave) throws IOException {
        java.nio.file.Files.createDirectories(directory.resolve("tiles/forest"));
        java.nio.file.Files.writeString(directory.resolve(BURROW_CAVE), cave);
        Files real = Gdx.files;
        Gdx.files = new OverlayFiles(real, directory);
        try {
            return new Level(harness.assets(), harness.game(), new Player(harness.assets(), harness.game(), 0, 0), "forest-2", Rectangle::new);
        } finally {
            Gdx.files = real;
        }
    }

    /**
     * A tall cave's stone must hang within 8 px of the picture's top for a hero in its zone (#981, D309, {@link FallingTrapLayout#lipInView}). The shipped cave with its step over
     * ledge B back at y 96, as first drawn, and the stone hung from it, is refused at load for that and nothing else: the same cave unchanged loads.
     */
    @Test void aStoneOfTheTallCaveThatHangsOverThePicturesTopFailsTheLoad() throws IOException {
        String shipped = Gdx.files.internal(BURROW_CAVE).readString("UTF-8");
        assertTrue(shipped.contains(STEP) && shipped.contains(STONE_OVER_B), "the cave still has the step and the stone this case moves");
        assertNotNull(forestTwoWithTheCave(shipped), "the shipped cave loads");
        String first = shipped.replace(STEP, STEP.replace("height=\"80\"", "height=\"48\"")).replace(STONE_OVER_B, STONE_OVER_B.replace("y=\"144\"", "y=\"112\""));
        RuntimeException refused = assertThrows(RuntimeException.class, () -> forestTwoWithTheCave(first));
        assertTrue(String.valueOf(refused.getMessage()).contains("over the picture's top"), String.valueOf(refused));
        assertTrue(String.valueOf(refused.getMessage()).contains("[9742]") || String.valueOf(refused.getMessage()).contains("9742"), String.valueOf(refused));
    }
}
