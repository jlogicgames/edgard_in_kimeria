package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.effects.Shaders;
import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.effects.SoftDot;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.tiled.ForegroundGroup;
import com.jlogicsoftware.kimeria.tiled.SceneryLayer;
import com.jlogicsoftware.kimeria.tiled.TiledMapData;
import com.jlogicsoftware.kimeria.tiled.TiledObject;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * The harness parses the maps of a level once per JVM and builds every level it gives through `room` or `roomOf` over a copy of that plan (#1119). That holds only while a copy is
 * its own: a test that adds an object to a room or changes a property, and a level played hard, reset and entered room by room, must leave the shared plan as it
 * was parsed, so that the next copy gives the runs of a fresh parse.
 */
class LevelPlanReuseTest {
    private static final float STEP = HeadlessLevelHarness.STEP;
    private static final int FRAMES = 60 * 8, RUNS = 6, JUMP_ONE_IN = 20, JUMP_HOLD = 12;
    private static final String[][] ROOMS = {{"forest-1", "forest-1-mob"}, {"forest-2", "forest-roost"}, {"forest-3", "forest-teeth"}};
    private final HeadlessLevelHarness h = new HeadlessLevelHarness();
    private final Rectangle view = new Rectangle();

    @BeforeEach void setUp() { h.setUp(); }
    @AfterEach void tearDown() { Shaders.dispose(); SoftDot.dispose(); h.restoreGlobals(); }

    private Level over(LevelPlan plan, String map, String room) { return h.roomOver(plan, map, room, () -> view); }

    /** Right held, jump pressed at random from a seed, a restart before each run: where the hero stands at the end of each run and whether he was hit. */
    private String play(Level level, int pass) {
        StringBuilder out = new StringBuilder();
        for (int r = 0; r < RUNS; r++) {
            Random random = new Random(31L * pass + r);
            level.resetCurrentRoom(new Player(h.assets(), h.game(), 0, 0));
            int jumpLeft = 0;
            for (int f = 0; f < FRAMES; f++) {
                h.held.clear();
                h.held.add(Input.Keys.D);
                if (jumpLeft == 0 && level.player.isOnGround() && random.nextInt(JUMP_ONE_IN) == 0) jumpLeft = JUMP_HOLD;
                if (jumpLeft > 0) { h.held.add(Input.Keys.J); jumpLeft--; }
                level.update(STEP);
                if (level.player.isGotHit()) break;
            }
            out.append(level.currentRoomName()).append('@').append(level.player.position.x).append(',').append(level.player.position.y).append(level.player.isGotHit() ? 'x' : '.').append(' ');
        }
        h.held.clear();
        return out.toString();
    }

    /** The cache is in use: without this the other tests here would pass over a harness that parses every time. */
    @Test void theHarnessParsesALevelOnce() {
        h.room("forest-1", "forest-1-mob");
        int parses = HeadlessLevelHarness.parses();
        h.room("forest-1", "forest-1-traps");
        h.roomOf("forest-1", 0);
        assertEquals(parses, HeadlessLevelHarness.parses(), "a level built before is parsed again");
    }

    /** What a test changes in the drawn layers of its level stays in that level. */
    @Test void aChangedLayerStaysInItsCopy() {
        LevelPlan shared = LevelPlan.load(h.assets(), "forest-1");
        LevelPlan changed = shared.copy();
        SceneryLayer layer = changed.world.sceneryLayers.get(0);
        float opacity = layer.opacity;
        int gid = layer.gids[0];
        layer.opacity = opacity / 2;
        layer.gids[0] = gid + 1;
        ForegroundGroup group = changed.rooms.get(1).map.foregroundGroups.get(0);
        float x = group.x[0];
        group.x[0] = x + 16;
        LevelPlan next = shared.copy();
        assertEquals(opacity, next.world.sceneryLayers.get(0).opacity);
        assertEquals(gid, next.world.sceneryLayers.get(0).gids[0]);
        assertEquals(x, next.rooms.get(1).map.foregroundGroups.get(0).x[0]);
    }

    /** What a test changes in the map of a level the harness gave it does not reach the next one. */
    @Test void theHarnessHandsEachLevelItsOwnMaps() {
        Level first = h.room("forest-1", "forest-1-mob");
        int spawns = first.map().layer("SpawnPoints").size();
        first.map().layer("SpawnPoints").clear();
        first.worldMap().properties.put("changed", "true");
        Level next = h.room("forest-1", "forest-1-mob");
        assertEquals(spawns, next.map().layer("SpawnPoints").size());
        assertNull(next.worldMap().properties.get("changed"));
    }

    /** A field added to a map class and forgotten in its `copy` would give a test another map than the game's. */
    @Test void aCopyHasEveryValueOfAFreshParseAndNothingToChangeInCommon() {
        for (int i = 0; i <= 4; i++) {
            LevelPlan shared = LevelPlan.load(h.assets(), "forest-" + i);
            LevelPlan copy = shared.copy();
            same(LevelPlan.load(h.assets(), "forest-" + i), copy, "forest-" + i, new IdentityHashMap<>());
            apart(shared, copy, "forest-" + i, new IdentityHashMap<>());
        }
    }

    /** Fields a copy may share with its original: nothing writes to them after the parse. */
    private static final Set<String> SHARED = Set.of("LevelPlan.properties", "LevelPlan.places", "TiledMapData.tileRegions", "TiledMapData.tilesets", "TiledMapData.assets");

    /** Equal values, field by field through the project's classes; a libGDX picture is not compared. */
    private static void same(Object a, Object b, String at, Map<Object, Object> seen) {
        if (a == null || b == null) { assertEquals(a, b, at); return; }
        if (a.getClass().getName().startsWith("com.badlogic.gdx.graphics") || a instanceof Assets || seen.put(a, b) == b) return;
        if (a.getClass().isArray()) {
            assertEquals(Array.getLength(a), Array.getLength(b), at);
            for (int i = 0; i < Array.getLength(a); i++) same(Array.get(a, i), Array.get(b, i), at + "[" + i + "]", seen);
        } else if (a instanceof List<?> list) {
            assertEquals(list.size(), ((List<?>) b).size(), at);
            for (int i = 0; i < list.size(); i++) same(list.get(i), ((List<?>) b).get(i), at + "[" + i + "]", seen);
        } else if (a instanceof Map<?, ?> map) {
            assertEquals(map.keySet(), ((Map<?, ?>) b).keySet(), at);
            map.forEach((key, value) -> same(value, ((Map<?, ?>) b).get(key), at + "." + key, seen));
        } else if (a.getClass().getName().startsWith("com.jlogicsoftware") && !(a instanceof Enum<?>)) {
            for (Field field : fields(a)) same(read(field, a), read(field, b), at + "." + field.getName(), seen);
        } else assertEquals(a, b, at);
    }

    /** No map, object, layer, group, list or array of the copy is the original's own. */
    private static void apart(Object a, Object b, String at, Map<Object, Object> seen) {
        if (a == null || seen.put(a, b) == b) return;
        boolean changeable = a.getClass().isArray() ? Array.getLength(a) > 0
                : a instanceof List<?> list ? !list.isEmpty()
                : a instanceof Map<?, ?> map ? !map.isEmpty()
                : a instanceof TiledMapData || a instanceof TiledObject || a instanceof SceneryLayer || a instanceof ForegroundGroup;
        if (changeable) assertNotSame(a, b, at);
        if (a.getClass().isArray()) {
            if (!a.getClass().getComponentType().isPrimitive() && !a.getClass().getComponentType().getName().startsWith("com.badlogic"))
                for (int i = 0; i < Array.getLength(a); i++) apart(Array.get(a, i), Array.get(b, i), at + "[" + i + "]", seen);
        } else if (a instanceof List<?> list) {
            for (int i = 0; i < list.size(); i++) apart(list.get(i), ((List<?>) b).get(i), at + "[" + i + "]", seen);
        } else if (a instanceof Map<?, ?> map) {
            map.forEach((key, value) -> apart(value, ((Map<?, ?>) b).get(key), at + "." + key, seen));
        } else if (a instanceof LevelPlan || a instanceof RoomMap || a instanceof TiledMapData || a instanceof TiledObject || a instanceof SceneryLayer || a instanceof ForegroundGroup) {
            for (Field field : fields(a))
                if (!SHARED.contains(field.getDeclaringClass().getSimpleName() + "." + field.getName()))
                    apart(read(field, a), read(field, b), at + "." + field.getName(), seen);
        }
    }

    private static List<Field> fields(Object o) {
        List<Field> out = new ArrayList<>();
        for (Class<?> c = o.getClass(); c != Object.class && c != Record.class; c = c.getSuperclass())
            for (Field field : c.getDeclaredFields())
                if (!Modifier.isStatic(field.getModifiers())) { field.setAccessible(true); out.add(field); }
        return out;
    }

    private static Object read(Field field, Object o) {
        try {
            return field.get(o);
        } catch (IllegalAccessException e) {
            throw new AssertionError(e);
        }
    }

    @Test void aCopyOfAPlanGivesTheRunsOfAFreshParseWhateverBecameOfEarlierCopies() {
        for (String[] where : ROOMS) {
            LevelPlan shared = LevelPlan.load(h.assets(), where[0]);
            over(shared.copy(), where[0], where[1]).map().layer("SpawnPoints").clear(); // a copy emptied of its monsters and traps
            for (int pass = 0; pass < 3; pass++) {
                String reused = play(over(shared.copy(), where[0], where[1]), pass);
                String fresh = play(over(LevelPlan.load(h.assets(), where[0]), where[0], where[1]), pass);
                assertEquals(fresh, reused, where[1] + " pass " + pass + ": a level built over a copy of a played plan differs from a fresh parse");
            }
        }
    }
}
