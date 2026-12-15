package com.jlogicsoftware.kimeria.testsupport;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Files;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.GL20;
import com.jlogicsoftware.kimeria.effects.VisualFx;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.world.Level;
import java.util.HashMap;
import java.util.Map;

/**
 * The left edge of a room as the level reports it ({@code currentRoomBounds().x}), for the constants of a test class that cannot hold a level (#977):
 * a test writes {@code RoomEdge.x("forest-1", "forest-1-spider") + 720}, so it holds on the long map and on a room that starts at x 0 alike.
 * Each map is walked once per JVM along its main route; a side room is not on it (read {@code currentRoomBounds()} once inside).
 * The walk leaves every global the harness touches ({@code VisualFx.enabled} and the {@code Gdx} stubs) as the caller had it, also when it throws:
 * a test may read an edge in the middle of its body.
 */
public final class RoomEdge {
    private static final Map<String, Map<String, Float>> EDGES = new HashMap<>();

    private RoomEdge() {}

    public static synchronized float x(String map, String room) {
        Float x = EDGES.computeIfAbsent(map, RoomEdge::walk).get(room);
        if (x == null) throw new AssertionError(map + " has no room named " + room + " on its main route");
        return x;
    }

    static Map<String, Float> walk(String map) {
        boolean fx = VisualFx.enabled;
        Application app = Gdx.app; Graphics graphics = Gdx.graphics; Input input = Gdx.input; Files files = Gdx.files;
        GL20 gl = Gdx.gl, gl20 = Gdx.gl20;
        HeadlessLevelHarness harness = new HeadlessLevelHarness();
        try {
            harness.setUp();
            Map<String, Float> edges = new HashMap<>();
            Level level = harness.roomOf(map, 0);
            edges.put(level.currentRoomName(), level.currentRoomBounds().x);
            while (level.hasNextRoom()) {
                level.enterNextRoom(new Player(harness.assets(), harness.game(), 0, 0));
                edges.put(level.currentRoomName(), level.currentRoomBounds().x);
            }
            return edges;
        } finally {
            harness.restoreGlobals();
            VisualFx.enabled = fx;
            Gdx.app = app; Gdx.graphics = graphics; Gdx.input = input; Gdx.files = files;
            Gdx.gl = gl; Gdx.gl20 = gl20;
        }
    }
}
