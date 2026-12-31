package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Files;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.jlogicsoftware.kimeria.testsupport.BuiltLevels;
import com.jlogicsoftware.kimeria.testsupport.FilesOver;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.world.RoomTraces.Room;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * A room depends on no other room (D286). Every room and every cave is loaded with no other room's map on the disk, bare rooms standing
 * where its level has others, and a few seeded runs must equal the same runs in the real level to the last bit ({@link RoomTraces}). The one thing a room may
 * name is the cave of its decoy portal, and that is a bare one here too.
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class RoomAloneTest {
    private static final String MAP = ".tmx", BEFORE = "bare-before", AFTER = "bare-after";
    /** Four blind runs and two armed ones. */
    private static final int[] SAMPLE = {0, 1, 2, 3, RoomTraces.BLIND, RoomTraces.BLIND + 1};

    private final HeadlessLevelHarness harness = new HeadlessLevelHarness();
    private final RoomTraces traces = new RoomTraces(harness);

    @BeforeAll void setUp() { harness.setUp(); }
    @AfterAll void tearDown() { harness.restoreGlobals(); }

    /** Where the maps of a level lie: its name without the number, as {@link LevelPlan} looks for them. */
    private static String folder(String level) { return "tiles/" + level.replaceFirst("-\\d+$", "") + "/"; }

    /** The game's files with one map of a room; the bare rooms and the list that names them are the only others. */
    private static final class Alone extends FilesOver {
        private final String folder, shown;
        private final Map<String, String> bare = new HashMap<>();

        Alone(Files base, Room room, RoomLayout layout) {
            super(base);
            folder = folder(room.map());
            shown = folder + room.name() + MAP;
            String routeName = room.cave() ? room.longRoom() : room.name();
            List<String> route = layout.rooms.subList(0, layout.linearCount).stream().map(RoomLayout.Room::id).toList();
            int at = route.indexOf(routeName);
            String properties = base.internal("tiles/" + room.map() + ".level").readString("UTF-8").lines().filter(line -> line.startsWith("property")).collect(Collectors.joining("\n"));
            bare.put("tiles/" + room.map() + ".level", properties + (at > 0 ? "\nroom " + BEFORE : "") + "\nroom " + routeName + (at < route.size() - 1 ? "\nroom " + AFTER : ""));
            bare.put(folder + BEFORE + MAP, bareRoom("Room", BEFORE, ""));
            bare.put(folder + AFTER + MAP, bareRoom("Room", AFTER, ""));
            if (room.cave()) bare.put(folder + room.longRoom() + MAP, bareRoom("Room", room.longRoom(), marker(5, room.side(), "DecoyPortal", 320, 32, 48) + marker(6, room.side(), "DecoyStart", 240, 0, 0)));
            else if (layout.decoyIn(at) != null) bare.put(folder + layout.decoyIn(at).side() + MAP, bareRoom("SideRoom", layout.decoyIn(at).side(), marker(5, layout.decoyIn(at).side(), "ReturnPortal", 320, 32, 48)));
        }

        @Override public FileHandle internal(String path) {
            if (bare.containsKey(path)) return text(path, bare.get(path));
            boolean level = path.startsWith("tiles/") && (path.endsWith(MAP) || path.endsWith(".level"));
            if (level && !path.equals(shown) && !path.equals(folder + "backdrop" + MAP)) return base.internal("no-such-file/" + path);
            return base.internal(path);
        }

        private static String marker(int id, String name, String type, int x, int width, int height) {
            return "<object id=\"" + id + "\" name=\"" + name + "\" type=\"" + type + "\" x=\"" + x + "\" y=\"256\" width=\"" + width + "\" height=\"" + height + "\"/>";
        }

        private static String bareRoom(String kind, String name, String markers) {
            return "<?xml version=\"1.0\"?><map width=\"40\" height=\"23\" tilewidth=\"16\" tileheight=\"16\"><objectgroup name=\"Rooms\">"
                + "<object id=\"1\" name=\"" + name + "\" type=\"" + kind + "\" x=\"0\" y=\"0\" width=\"640\" height=\"368\"/>" + marker(2, name, "RoomStart", 64, 0, 0) + marker(3, name, "RoomExit", 560, 32, 48)
                + markers + "</objectgroup><objectgroup name=\"Collisions\"><object id=\"4\" x=\"0\" y=\"304\" width=\"640\" height=\"64\"/></objectgroup></map>";
        }
    }

    @TestFactory Stream<DynamicTest> everyRoomPlaysAloneAsInItsLevel() {
        List<Room> rooms = traces.rooms(BuiltLevels.names());
        Map<String, RoomLayout> layouts = new HashMap<>();
        for (Room room : rooms) layouts.computeIfAbsent(room.map(), level -> LevelPlan.load(harness.assets(), level).layout);
        return rooms.stream().map(room -> DynamicTest.dynamicTest(room.name(), () -> {
            Files real = Gdx.files;
            for (int run : SAMPLE) {
                RoomTraces.Trace level = traces.recordFresh(room, run), alone;
                Gdx.files = new Alone(real, room, layouts.get(room.map()));
                try { alone = traces.recordFresh(room, run); } finally { Gdx.files = real; }
                assertNull(RoomTracesTest.firstDifference(level, alone), room.name() + " run " + run + ": in its level against alone");
            }
        }));
    }

    /** A map that no list and no portal names would never be played, and nothing on the web could tell: there is no folder to look into. */
    @Test void everyRoomMapIsInExactlyOneLevel() throws IOException {
        List<String> maps;
        try (Stream<Path> files = java.nio.file.Files.walk(Path.of("../assets/tiles"), 2)) {
            maps = files.map(file -> file.getFileName().toString()).filter(name -> name.endsWith(MAP) && !name.equals("backdrop" + MAP)).map(name -> name.substring(0, name.length() - MAP.length())).sorted().toList();
        }
        assertEquals(maps, traces.rooms(BuiltLevels.names()).stream().map(Room::name).sorted().toList());
    }

    /** {@link Alone} hides the other maps: the real list cannot be loaded over it. */
    @Test void theOtherRoomsAreReallyHidden() {
        Files real = Gdx.files;
        Room first = traces.rooms().get(0);
        RoomLayout layout = LevelPlan.load(harness.assets(), first.map()).layout;
        Gdx.files = new Alone(real, first, layout);
        try {
            assertFalse(Gdx.files.internal(folder(first.map()) + layout.rooms.get(1).id() + MAP).exists());
            assertThrows(IllegalArgumentException.class, () -> LevelPlan.load(harness.assets(), "forest-4"));
        } finally { Gdx.files = real; }
    }
}
