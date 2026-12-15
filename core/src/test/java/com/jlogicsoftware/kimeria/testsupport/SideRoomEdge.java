package com.jlogicsoftware.kimeria.testsupport;

import com.jlogicsoftware.kimeria.world.Level;
import java.util.HashMap;
import java.util.Map;

/**
 * The left edge of a side room (a den or a cave behind a decoy portal, #977) as the level reports it, for the constants of a test class:
 * {@link RoomEdge} walks only the main route and does not reach these. Read once per JVM; call it from a static initializer of the test
 * class (before the test's own harness is set up), never in the middle of a running test, as it sets up a harness of its own.
 */
public final class SideRoomEdge {
    private static final Map<String, Map<String, Float>> EDGES = new HashMap<>();

    private SideRoomEdge() {}

    public static synchronized float x(String map, String room) {
        Float x = EDGES.computeIfAbsent(map, SideRoomEdge::read).get(room);
        if (x == null) throw new AssertionError(map + " has no side room named " + room);
        return x;
    }

    private static Map<String, Float> read(String map) {
        HeadlessLevelHarness harness = new HeadlessLevelHarness();
        harness.setUp();
        try {
            Map<String, Float> edges = new HashMap<>();
            Level level = harness.roomOf(map, 0);
            for (int i = 0; i < level.roomLayout.rooms.size(); i++) if (level.roomLayout.isSide(i)) edges.put(level.roomLayout.rooms.get(i).id(), level.roomLayout.rooms.get(i).bounds().x);
            return edges;
        } finally { harness.restoreGlobals(); }
    }
}
