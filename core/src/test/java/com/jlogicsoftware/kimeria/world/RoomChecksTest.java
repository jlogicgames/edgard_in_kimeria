package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Files;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.params.provider.Arguments.arguments;

/**
 * Every load check is really called, for every room (#977). Each case puts one thing that only its own check refuses into the second of three rooms, which
 * the level never spawns on load, and expects the load to fail with that check's reason: a check that {@link RoomChecks} no longer calls lets the map load.
 * The rules behind the reasons have their own tests beside each trap and monster.
 */
class RoomChecksTest {
    /** The room under test stands at this x; the cases give their objects relative to it. Its floor's top is {@value #FLOOR}. */
    private static final int ROOM = 320, FLOOR = 320;

    /**
     * Three rooms on one floor line (entry 320 px, tested 960 px, last 320 px wide) and the side room of the tested room's decoy. The tested room: entrance
     * at 32, checkpoint at 480, its start at 700, decoy at 800, exit at 880, a wall over 0 to 16.
     */
    private static final String MAP = """
        <?xml version="1.0"?><map width="140" height="23" tilewidth="16" tileheight="16">
        <objectgroup name="Rooms">
        <object id="101" name="entry" type="Room" x="0" y="0" width="320" height="368"/>
        <object id="102" name="entry" type="RoomStart" x="32" y="272"/>
        <object id="103" name="entry" type="RoomExit" x="272" y="272" width="32" height="48"/>
        <object id="104" name="tested" type="Room" x="320" y="0" width="960" height="368"/>
        <object id="105" name="tested" type="RoomStart" x="352" y="272"/>
        <object id="106" name="tested" type="RoomExit" x="1200" y="272" width="32" height="48"/>
        <object id="107" name="last" type="Room" x="1280" y="0" width="320" height="368"/>
        <object id="108" name="last" type="RoomStart" x="1312" y="272"/>
        <object id="109" name="side" type="SideRoom" x="1600" y="0" width="640" height="368"/>
        <object id="110" name="side" type="RoomStart" x="1700" y="272"/>
        <object id="111" name="side" type="RoomExit" x="2160" y="272" width="32" height="48"/>
        <object id="112" name="side" type="ReturnPortal" x="1616" y="272" width="32" height="48"/>
        <object id="113" name="side" type="DecoyPortal" x="1120" y="272" width="32" height="48"/>
        <object id="114" name="side" type="DecoyStart" x="1020" y="272"/>
        </objectgroup>
        <objectgroup name="SpawnPoints">
        <object id="1" type="Player" x="32" y="272" width="48" height="48"/>
        <object id="3" type="Checkpoint" x="800" y="288" width="16" height="32"/>
        <object id="9" type="Deadline" x="-1000" y="384" width="5000" height="16"/>
        </objectgroup>
        <objectgroup name="Collisions">
        <object id="11" x="0" y="320" width="320" height="48"/>
        <object id="12" x="320" y="320" width="960" height="48"/>
        <object id="13" x="1280" y="320" width="320" height="48"/>
        <object id="14" x="1600" y="320" width="640" height="48"/>
        <object id="15" type="Wall" x="320" y="0" width="16" height="320"/>
        </objectgroup>
        <objectgroup name="Hints"></objectgroup></map>
        """;

    @TempDir Path directory;
    private final HeadlessLevelHarness harness = new HeadlessLevelHarness();

    @BeforeEach void setUp() { harness.setUp(); }
    @AfterEach void restoreGlobals() { harness.restoreGlobals(); }

    private Level load(String map) throws IOException {
        Path file = directory.resolve("checked.tmx");
        java.nio.file.Files.writeString(file, map);
        Files real = Gdx.files;
        Gdx.files = (Files) Proxy.newProxyInstance(Files.class.getClassLoader(), new Class<?>[]{Files.class}, (proxy, method, args) -> {
            if (method.getName().equals("internal") && "tiles/checked.tmx".equals(args[0])) return new FileHandle(file.toFile());
            try { return method.invoke(real, args); } catch (InvocationTargetException e) { throw e.getCause(); }
        });
        try {
            return new Level(harness.assets(), harness.game(), new Player(harness.assets(), harness.game(), 0, 0), "checked", Rectangle::new);
        } finally {
            Gdx.files = real;
        }
    }

    /** An object of the tested room; {@code properties} are name, value pairs. */
    private static String object(int id, String type, int x, int y, int width, int height, String... properties) {
        StringBuilder xml = new StringBuilder("<object id=\"" + id + "\" name=\"n" + id + "\" type=\"" + type + "\" x=\"" + (ROOM + x) + "\" y=\"" + y
            + "\" width=\"" + width + "\" height=\"" + height + "\"><properties>");
        for (int i = 0; i < properties.length; i += 2) xml.append("<property name=\"").append(properties[i]).append("\" value=\"").append(properties[i + 1]).append("\"/>");
        return xml + "</properties></object>";
    }

    /** {@link #MAP} with {@code objects} added to the group {@code layer}. */
    private static String with(String layer, String... objects) {
        return MAP.replace("<objectgroup name=\"" + layer + "\">", "<objectgroup name=\"" + layer + "\">" + String.join("", objects));
    }

    /** {@link #MAP} with {@code from}, which stands in it once, replaced. */
    private static String changed(String from, String to) {
        assertEquals(2, MAP.split(java.util.regex.Pattern.quote(from), -1).length, from);
        return MAP.replace(from, to);
    }

    private static Arguments spawn(String check, String reason, String... objects) { return arguments(check, with("SpawnPoints", objects), reason); }

    /** The check, the map only it refuses, and its reason. */
    static Stream<Arguments> brokenMaps() {
        return Stream.of(
            // the traps, each in the air, without its floor or of a wrong shape
            spawn("falling branch", "needs property zoneX", object(2, "FallingBranch", 240, 100, 32, 16)),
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
            spawn("rolling trunk", "needs solid floor", object(2, "RollingTrunk", 600, 200, 48, 48, "trigger", "744")),
            spawn("snare", "needs a floor whose top", object(2, "Snare", 240, 200, 24, 6, "bend", "left")),
            spawn("bramble chase", "must fill its room's left end", object(2, "BrambleChase", 240, 0, 56, 368, "start", "700")),
            // the monsters and the boss
            spawn("beetle", "must crawl on floor without gaps", object(2, "Beetle", 240, 200, 24, 16)),
            spawn("flying beetle", "above the surface", object(2, "FlyingBeetle", 240, 120, 40, 32)),
            spawn("mosquito swarm", "flies above the camera's view of its room", object(2, "MosquitoSwarm", 240, 0, 22, 18)),
            spawn("spider", "must crawl on floor without gaps", object(2, "Spider", 240, 200, 32, 16)),
            spawn("snail", "must crawl on floor without gaps", object(2, "Snail", 240, 200, 24, 16)),
            spawn("hedgehog", "must shuffle on floor without gaps", object(2, "Hedgehog", 240, 200, 24, 16)),
            spawn("magpie", "needs a trunk property", object(2, "Magpie", 640, 136, 32, 24)),
            spawn("magpie's perch", "perches on rock only in a cave", object(2, "Magpie", 640, 136, 32, 24, "trunk", "left", "perch", "rock")),
            spawn("wolf", "needs a range of at least", object(2, "Wolf", 640, 296, 48, 24)),
            spawn("owl", "needs a trunk property", object(2, "Owl", 640, 64, 32, 32)),
            spawn("boss", "summon place", object(2, "Boss", 480, 288, 48, 32), object(4, "BossLift", 0, 40, 960, 16)),
            // the levers, ladders, doors and zones
            spawn("a lever's target", "is no mechanism of its room", object(2, "Trigger", 240, 304, 16, 16, "target", "999")),
            spawn("a lever's name", "no mechanism of its room has its name", object(2, "Trigger", 240, 304, 16, 16)),
            spawn("ladder clearance", "(D126)", object(2, "Ladder", 240, 208, 16, 112), object(4, "Stone", 270, 308, 12, 12)),
            arguments("gated exit", changed("<object id=\"106\" name=\"tested\" type=\"RoomExit\" x=\"1200\" y=\"272\" width=\"32\" height=\"48\"/>",
                "<object id=\"106\" name=\"tested\" type=\"RoomExit\" x=\"1200\" y=\"272\" width=\"32\" height=\"48\"><properties><property name=\"dormant\" value=\"true\"/></properties></object>"),
                "needs exactly one Trigger"),
            arguments("decoy start", changed("type=\"DecoyStart\" x=\"1020\"", "type=\"DecoyStart\" x=\"1110\""), "from the decoy"),
            arguments("return portal", changed("type=\"ReturnPortal\" x=\"1616\"", "type=\"ReturnPortal\" x=\"1700\""), "from its return portal"),
            arguments("hint zone", with("Hints", object(2, "Hint", -100, 0, 640, 320, "controls", "true")), "Hint crosses a room boundary"),
            arguments("a zone of another type", with("Hints", object(2, "Decor", 240, 200, 64, 64)), "holds only Hint objects"),
            arguments("a flat hint zone", with("Hints", object(2, "Hint", 240, 200, 64, 0, "controls", "true")), "Hint needs positive bounds"),
            arguments("an empty hint", with("Hints", object(2, "Hint", 240, 200, 64, 64)), "Hint needs a message, controls or a coach step"),
            arguments("a touch hint alone", with("Hints", object(2, "Hint", 240, 200, 64, 64, "controls", "true", "touchMessage", "X")), "touchMessage needs a message"),
            arguments("an object outside the rooms", with("SpawnPoints", object(2, "Bat", 240, -200, 16, 16)), "outside rooms"),
            arguments("a solid outside the rooms", with("Collisions", object(2, "Wall", 240, -200, 16, 16)), "outside rooms"),
            arguments("a hint outside the rooms", with("Hints", object(2, "Hint", 240, -200, 16, 16, "controls", "true")), "outside rooms"),
            arguments("no deadline", changed("type=\"Deadline\"", "type=\"Decor\"").replace("x=\"-1000\" y=\"384\" width=\"5000\"", "x=\"400\" y=\"0\" width=\"16\""), "needs a Deadline"),
            arguments("flat deadline", changed("width=\"5000\" height=\"16\"", "width=\"5000\" height=\"0\""), "Deadline needs positive bounds"),
            // the steps inside the checks that build their trap first
            spawn("bramble over the entrance", "its danger area covers the room entrance", object(2, "Bramble", 16, 296, 64, 24, "root", "left")),
            spawn("puffball at the room's edge", "its danger area leaves the room", object(2, "Puffball", 944, 304, 16, 16)),
            spawn("puffball over the checkpoint", "its danger area covers the room checkpoint", object(2, "Puffball", 480, 304, 16, 16)),
            spawn("vine over the exit", "its danger area covers the room exit", object(2, "ThornVine", 880, 252, 24, 40)),
            spawn("a lift under the hive", "stands in its stinger band", object(2, "HangingHive", 240, 200, 24, 32), object(4, "Escalator", 230, 290, 48, 16)),
            spawn("hive over the checkpoint", "its danger area covers the room checkpoint", object(2, "HangingHive", 476, 200, 24, 32)),
            spawn("a lift in the jet", "stands in its jet", object(2, "EmberFissure", 240, 316, 16, 12), object(4, "Escalator", 230, 270, 48, 16)),
            spawn("fissure under a cave's way back", "its danger area covers the room return portal", object(2, "EmberFissure", 1304, 316, 16, 12)),
            spawn("fissure under the checkpoint", "its danger area covers the room checkpoint", object(2, "EmberFissure", 480, 316, 16, 12)),
            spawn("leg-hold under the checkpoint", "its danger area covers the room checkpoint", object(2, "LegHold", 472, 304, 32, 16)),
            spawn("snare under the checkpoint", "its loop covers the room checkpoint", object(2, "Snare", 476, 314, 24, 6, "bend", "left")));
    }

    @Test void theMapTheCasesBreakLoads() throws IOException {
        Level level = load(MAP);
        assertEquals(List.of("entry", "tested", "last", "side"), level.roomLayout.rooms.stream().map(RoomLayout.Room::id).toList());
        assertEquals(ROOM, level.roomLayout.rooms.get(1).bounds().x);
        assertEquals(FLOOR, level.map().layer("Collisions").get(1).y);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("brokenMaps")
    void aBrokenRoomFailsTheLoadBeforeTheHeroReachesIt(String check, String map, String reason) {
        RuntimeException refused = assertThrows(RuntimeException.class, () -> load(map), check);
        assertTrue(String.valueOf(refused.getMessage()).contains(reason), check + ": " + refused);
    }
}
