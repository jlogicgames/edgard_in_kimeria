package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.tiled.TiledMapData;
import com.jlogicsoftware.kimeria.tiled.TiledObject;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * One room of a level: its {@link RoomLayout.Room} and the map objects that stand in it (#977). Checks, spawning and collisions read a room through this
 * view, so nothing in a room can lean on a neighbour. The Forest's maps still hold a whole level, so it is a thin filter over that map, at the map's
 * coordinates. Load and room change only: every call allocates.
 */
public final class RoomMap {
    /** The lethal volume under the level, the one object that belongs to no room. */
    static final String DEADLINE = "Deadline";
    static final String SPAWN_POINTS = "SpawnPoints", COLLISIONS = "Collisions", HINTS = "Hints";

    public final RoomLayout.Room room;
    /** The decoy portal in this room (D205) and, in a side room, the one that leads here; null without one. */
    final RoomLayout.Decoy decoy, decoyTo;
    final TiledMapData map;
    private final RoomLayout layout;
    private final int index;

    RoomMap(TiledMapData map, RoomLayout layout, int index) {
        this.map = map;
        this.layout = layout;
        this.index = index;
        room = layout.rooms.get(index);
        decoy = layout.decoyIn(index);
        decoyTo = layout.decoyTo(index);
    }

    /** Every room of a level, in the order of {@link RoomLayout#rooms}. */
    static List<RoomMap> of(TiledMapData map, RoomLayout layout) {
        List<RoomMap> rooms = new ArrayList<>();
        for (int i = 0; i < layout.rooms.size(); i++) rooms.add(new RoomMap(map, layout, i));
        return List.copyOf(rooms);
    }

    /** The room's objects of an object layer, in file order. An object in no room at all fails the load. */
    List<TiledObject> layer(String name) {
        List<TiledObject> own = new ArrayList<>();
        for (TiledObject o : map.layer(name)) if (!DEADLINE.equals(o.type) && layout.owner(o) == index) own.add(o);
        return own;
    }

    /** The boxes of the room's objects of a layer that {@code wanted} accepts. */
    List<Rectangle> boxes(String layer, Predicate<TiledObject> wanted) {
        List<Rectangle> boxes = new ArrayList<>();
        for (TiledObject o : layer(layer)) if (wanted.test(o)) boxes.add(RoomLayout.rect(o));
        return boxes;
    }

    /** What a monster may stand on: every collision box but quicksand. */
    List<Rectangle> floors() { return boxes(COLLISIONS, o -> !"QuickSand".equals(o.type)); }

    /** What nothing passes through: every collision box but quicksand and the one-way platforms. */
    List<Rectangle> solids() { return boxes(COLLISIONS, o -> !"QuickSand".equals(o.type) && !"Platform".equals(o.type)); }

    static final float VICTORY_PORTAL_WIDTH = 24;
    private static final float VICTORY_PORTAL_MARGIN = 16;

    /** The left edge of the portal that ends the level when the room's boss is dead (D59). */
    float victoryPortalX() { return room.bounds().x + room.bounds().width - VICTORY_PORTAL_WIDTH - VICTORY_PORTAL_MARGIN; }

    /** {@code box} lies inside the room, edges included, unlike {@code Rectangle.contains(Rectangle)}. */
    boolean holds(Rectangle box) {
        Rectangle b = room.bounds();
        return box.x >= b.x && box.y >= b.y && box.x + box.width <= b.x + b.width && box.y + box.height <= b.y + b.height;
    }
}
