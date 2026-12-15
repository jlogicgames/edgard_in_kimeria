package com.jlogicsoftware.kimeria.testsupport;

import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.world.Level;
import java.util.HashMap;
import java.util.Map;

/**
 * The left edge of a room as the level reports it ({@code currentRoomBounds().x}), for the constants of a test class that cannot hold a level (#977):
 * a test writes {@code RoomEdge.x("forest-1", "forest-1-spider") + 720}, so it holds on the long map and on a room that starts at x 0 alike.
 * Each map is walked once per JVM along its main route; a side room is not on it (read {@code currentRoomBounds()} once inside).
 */
public final class RoomEdge {
    private static final Map<String, Map<String, Float>> EDGES = new HashMap<>();

    private RoomEdge() {}

    public static synchronized float x(String map, String room) {
        Float x = EDGES.computeIfAbsent(map, RoomEdge::walk).get(room);
        if (x == null) throw new AssertionError(map + " has no room named " + room + " on its main route");
        return x;
    }

    private static Map<String, Float> walk(String map) {
        HeadlessLevelHarness harness = new HeadlessLevelHarness();
        harness.setUp();
        try {
            Map<String, Float> edges = new HashMap<>();
            Level level = harness.roomOf(map, 0);
            edges.put(level.currentRoomName(), level.currentRoomBounds().x);
            while (level.hasNextRoom()) {
                level.enterNextRoom(new Player(harness.assets(), harness.game(), 0, 0));
                edges.put(level.currentRoomName(), level.currentRoomBounds().x);
            }
            return edges;
        } finally { harness.restoreGlobals(); }
    }
}
