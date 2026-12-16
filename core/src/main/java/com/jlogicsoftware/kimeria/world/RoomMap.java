package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.tiled.TiledMapData;
import com.jlogicsoftware.kimeria.tiled.TiledObject;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * One room of a level (D286): its {@link RoomLayout.Room} and its own map. Checks, spawning and collisions read a room through this, so nothing in a room
 * can lean on another. Load and room change only: it allocates.
 */
public final class RoomMap {
    static final String CHECKPOINT = "Checkpoint";
    private static final String BOSS = "Boss";
    /** Where a room kills: a strip that far under its bottom edge, and that high. */
    private static final float DEADLINE_GAP = 16, DEADLINE_HEIGHT = 16;
    public static final String SPAWN_POINTS = "SpawnPoints", COLLISIONS = "Collisions", HINTS = "Hints";

    public final RoomLayout.Room room;
    /** The decoy portal in this room (D205) and, in a side room, the one that leads here; null without one. */
    final RoomLayout.Decoy decoy, decoyTo;
    public final TiledMapData map;
    /** The exit of the last room in the level's list: where a dead boss's portal opens, else the checkpoint; null in every other room. */
    final Rectangle levelEnd;
    /** {@link #levelEnd} as the {@code Checkpoint} the level ends on; null in a boss's room. No map holds one itself. */
    final TiledObject checkpoint;

    RoomMap(RoomLayout layout, int index, TiledMapData map) {
        this.map = map;
        room = layout.rooms.get(index);
        boolean last = index == layout.linearCount - 1;
        levelEnd = last ? RoomLayout.rect(layout.levelEnd) : null;
        checkpoint = last && map.layer(SPAWN_POINTS).stream().noneMatch(o -> BOSS.equals(o.type)) ? checkpoint(layout.levelEnd) : null;
        decoy = layout.decoyIn(index);
        decoyTo = layout.decoyTo(index);
        for (String layer : List.of(SPAWN_POINTS, COLLISIONS, HINTS)) for (TiledObject o : map.layer(layer)) requireInside(o);
    }

    /** The middle of every object lies in the room. */
    private void requireInside(TiledObject o) {
        Rectangle b = room.bounds();
        float x = o.x + o.width / 2, y = o.y + o.height / 2;
        if (x < b.x || x >= b.x + b.width || y < b.y || y >= b.y + b.height)
            throw new IllegalArgumentException("Object outside its room: " + o.describe() + " in " + map.path);
    }

    private static TiledObject checkpoint(TiledObject exit) {
        TiledObject o = new TiledObject();
        o.id = exit.id;
        o.name = o.type = CHECKPOINT;
        o.x = exit.x; o.y = exit.y; o.width = exit.width; o.height = exit.height;
        return o;
    }

    /** The objects of an object layer, in file order, the level's end first. */
    public List<TiledObject> layer(String name) {
        if (checkpoint == null || !SPAWN_POINTS.equals(name)) return map.layer(name);
        List<TiledObject> all = new ArrayList<>();
        all.add(checkpoint);
        all.addAll(map.layer(name));
        return all;
    }

    /** Where in the world's shared backdrop the room's map starts (property {@code backdropx}), so it looks at its own part of the distant forest. */
    float backdropX() { return map.propInt("backdropx", 0); }

    /** The strip under the room where the hero dies. */
    Rectangle deadline() {
        Rectangle b = room.bounds();
        return new Rectangle(b.x, b.y + b.height + DEADLINE_GAP, b.width, DEADLINE_HEIGHT);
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

    /** The portal that ends the level when the boss is dead (D59) opens at the left edge of {@link #levelEnd}. */
    static final float VICTORY_PORTAL_WIDTH = 24;

    /** {@code box} lies inside the room, edges included, unlike {@code Rectangle.contains(Rectangle)}. */
    boolean holds(Rectangle box) {
        Rectangle b = room.bounds();
        return box.x >= b.x && box.y >= b.y && box.x + box.width <= b.x + b.width && box.y + box.height <= b.y + b.height;
    }
}
