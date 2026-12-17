package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.tiled.TiledObject;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** What the six forest-0 lesson tests read off the map of their own room: its geometry, its objects and its hint zones. */
final class TutorialRoom {
    /**
     * Not gameplay objects, left out of the per-room object counts: the Decor scenery and vines (#239: no collision, no
     * hazard, no enemy) and the harmless HoneyFungus (D63: a trigger zone and a golden particle burst, no hitbox, nothing reads it;
     * {@code TutorialLevelTest} counts it). The lethal FalseHoneyFungus is a hazard and is not listed.
     */
    private static final Set<String> COSMETIC = Set.of("Decor", "HangingVine", "HoneyFungus");

    private final RoomMap room;

    TutorialRoom(Assets assets, String id) {
        room = LevelPlan.load(assets, "forest-0").rooms.stream().filter(r -> id.equals(r.room.id())).findFirst().orElseThrow();
    }

    float width() { return room.room.bounds().width; }
    Rectangle exit() { return room.room.exit(); }
    List<TiledObject> collisions() { return room.layer("Collisions"); }
    /** The gameplay objects. */
    List<TiledObject> objects() { return room.layer("SpawnPoints").stream().filter(o -> !COSMETIC.contains(o.type)).toList(); }
    List<TiledObject> ofType(String type) { return objects().stream().filter(o -> type.equals(o.type)).toList(); }
    TiledObject trap(String type) { return room.layer("SpawnPoints").stream().filter(o -> type.equals(o.type)).findFirst().orElseThrow(); }
    float objectX(String namePrefix) { return room.layer("SpawnPoints").stream().filter(o -> o.name.startsWith(namePrefix)).findFirst().orElseThrow().x; }

    TiledObject hint(String name) { return room.layer("Hints").stream().filter(o -> name.equals(o.name)).findFirst().orElseThrow(); }
    float hintStart(String name) { return hint(name).x; }
    float hintEnd(String name) { return hint(name).x + hint(name).width; }
    /** The two message zones touch without a gap, so a lingering text is always replaced by a true one. */
    void assertButts(String first, String second) { assertEquals(hintEnd(first), hintStart(second), first + " and " + second + " butt against each other"); }
}
