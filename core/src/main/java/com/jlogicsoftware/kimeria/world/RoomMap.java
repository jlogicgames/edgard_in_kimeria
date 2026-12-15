package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.tiled.TiledMapData;
import com.jlogicsoftware.kimeria.tiled.TiledObject;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * One room of a level: its {@link RoomLayout.Room}, its map and the map objects that stand in it (#977). Checks, spawning and collisions read a room
 * through this view, so nothing in a room can lean on a neighbour. A level that is not split yet is one long map all its rooms share; the view then
 * filters it. Load and room change only: every call allocates.
 */
public final class RoomMap {
    /** The lethal volume under a map that holds a whole level, the one object that belongs to no room. */
    static final String DEADLINE = "Deadline";
    private static final String CHECKPOINT = "Checkpoint", BOSS = "Boss";
    /** Where a room with its own map kills: a strip that far under its bottom edge, and that high. */
    private static final float DEADLINE_GAP = 16, DEADLINE_HEIGHT = 16;
    public static final String SPAWN_POINTS = "SpawnPoints", COLLISIONS = "Collisions", HINTS = "Hints";

    public final RoomLayout.Room room;
    /** The decoy portal in this room (D205) and, in a side room, the one that leads here; null without one. */
    final RoomLayout.Decoy decoy, decoyTo;
    public final TiledMapData map;
    private final RoomLayout layout;
    private final int index;
    /** The exit of the last room in the level's list: where a dead boss's portal opens, else the checkpoint; null in every other room. */
    final Rectangle levelEnd;
    /** {@link #levelEnd} as the {@code Checkpoint} the level ends on; null in a boss's room. */
    private final TiledObject checkpoint;

    RoomMap(RoomLayout layout, int index) {
        this.layout = layout;
        this.index = index;
        map = layout.mapOf(index);
        room = layout.rooms.get(index);
        boolean last = layout.levelEnd != null && index == layout.linearCount - 1;
        levelEnd = last ? RoomLayout.rect(layout.levelEnd) : null;
        checkpoint = last && map.layer(SPAWN_POINTS).stream().noneMatch(o -> BOSS.equals(o.type)) ? checkpoint(layout.levelEnd) : null;
        decoy = layout.decoyIn(index);
        decoyTo = layout.decoyTo(index);
    }

    private static TiledObject checkpoint(TiledObject exit) {
        TiledObject o = new TiledObject();
        o.id = exit.id;
        o.name = o.type = CHECKPOINT;
        o.x = exit.x; o.y = exit.y; o.width = exit.width; o.height = exit.height;
        return o;
    }

    /** The room's objects of an object layer, in file order, the level's end first. An object in no room at all fails the load. */
    public List<TiledObject> layer(String name) {
        List<TiledObject> own = new ArrayList<>();
        if (checkpoint != null && SPAWN_POINTS.equals(name)) own.add(checkpoint);
        for (TiledObject o : map.layer(name)) if (!DEADLINE.equals(o.type) && layout.owner(o, map) == index) own.add(o);
        return own;
    }

    /** Where in the world's shared backdrop the room's map starts (property {@code backdropx}), so it looks at its own part of the distant forest. */
    float backdropX() { return map.propInt("backdropx", 0); }

    /** Where the hero dies under the room: the strip under a room with its own map, the {@code Deadline} objects of any other map. */
    List<Rectangle> deadlines() {
        if (layout.levelEnd != null) return List.of(new Rectangle(room.bounds().x, room.bounds().y + room.bounds().height + DEADLINE_GAP, room.bounds().width, DEADLINE_HEIGHT));
        List<Rectangle> found = new ArrayList<>();
        for (TiledObject o : map.layer(SPAWN_POINTS)) {
            if (!DEADLINE.equals(o.type)) continue;
            if (o.width <= 0 || o.height <= 0) throw new IllegalArgumentException("Deadline needs positive bounds: " + o.id);
            found.add(RoomLayout.rect(o));
        }
        if (found.isEmpty()) throw new IllegalArgumentException("Level needs a Deadline SpawnPoint");
        return found;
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
    float victoryPortalX() { return levelEnd != null ? levelEnd.x : room.bounds().x + room.bounds().width - VICTORY_PORTAL_WIDTH - VICTORY_PORTAL_MARGIN; }

    /** {@code box} lies inside the room, edges included, unlike {@code Rectangle.contains(Rectangle)}. */
    boolean holds(Rectangle box) {
        Rectangle b = room.bounds();
        return box.x >= b.x && box.y >= b.y && box.x + box.width <= b.x + b.width && box.y + box.height <= b.y + b.height;
    }
}
