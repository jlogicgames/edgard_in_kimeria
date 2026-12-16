package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.jlogicsoftware.kimeria.tiled.TiledMapData;
import com.jlogicsoftware.kimeria.tiled.TiledObject;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The rooms of a level in play order, read from their maps ({@link LevelPlan}, D286). Coordinates are those of the room's own map and include Tiled
 * layer offsets.
 *
 * <p>A map holds one room: its {@code Room} marker, a {@code RoomStart} and a {@code RoomExit} of the same name. The first {@link #linearCount} rooms are
 * the level's straight list; the exit of the last one ends the level ({@link #levelEnd}). After them come the one-screen <b>side rooms</b> of the decoy
 * portals (D205, #854), marked {@code SideRoom}: they sit in {@link #rooms} so every lookup by index keeps working, but are never reached by "the next
 * room". Each is the target of one {@code DecoyPortal}, a rectangle in a long room, and of one {@code DecoyStart}, the point beside it where the hero
 * stands on return and on Continue, both named after the side room. A side room also carries one {@code ReturnPortal}, the rectangle where its way back
 * grows after 15 deaths in a row (#872, {@link SideRoomReturn}).
 */
public final class RoomLayout {
    /**
     * {@code leaves}: how many leaves drift down in the room (the {@code leaves} property of its {@code Room} marker, 0 = none, #473).
     * {@code exitId} is the id of the {@code RoomExit} marker (-1 with no exit); {@code dormantExit} is its {@code dormant} property (#852, D206): the
     * exit is hidden and dead until a {@code Trigger} whose {@code target} is that marker is pulled.
     * {@code cave} is the {@code cave} property of a {@code SideRoom} marker (#873): the room draws its rock instead of the forest and has no wind.
     */
    public record Room(String id, Rectangle bounds, Vector2 entrance, Rectangle exit, int leaves, String tale, boolean side, int exitId, boolean dormantExit, boolean cave) {
        public Room(String id, Rectangle bounds, Vector2 entrance, Rectangle exit, int leaves, String tale, boolean side, int exitId, boolean dormantExit) { this(id, bounds, entrance, exit, leaves, tale, side, exitId, dormantExit, false); }
        public Room(String id, Rectangle bounds, Vector2 entrance, Rectangle exit, int leaves, String tale, boolean side) { this(id, bounds, entrance, exit, leaves, tale, side, -1, false); }
        public Room(String id, Rectangle bounds, Vector2 entrance, Rectangle exit, int leaves, String tale) { this(id, bounds, entrance, exit, leaves, tale, false); }
        public Room(String id, Rectangle bounds, Vector2 entrance, Rectangle exit, int leaves) { this(id, bounds, entrance, exit, leaves, "", false); }
        public Room(String id, Rectangle bounds, Vector2 entrance, Rectangle exit) { this(id, bounds, entrance, exit, 0, "", false); }
    }
    /**
     * A decoy portal (D205): {@code rect} in room {@code longRoom} leads to {@code sideRoom} (indices into {@link #rooms}); {@code start} is where the hero
     * stands beside it, on return and on Continue; {@code back} is the rectangle in the side room where the return portal grows after repeated deaths (#872).
     */
    public record Decoy(String side, Rectangle rect, Vector2 start, int longRoom, int sideRoom, Rectangle back) { }
    /** The marker types of the decoy mechanism, also read by {@code tools/check_tiled_links.py}. */
    public static final String SIDE_ROOM = "SideRoom", DECOY_PORTAL = "DecoyPortal", DECOY_START = "DecoyStart", RETURN_PORTAL = "ReturnPortal";
    /** The property of a {@code SideRoom} marker that makes it a cave (#873); the main route stays a forest, so no other marker takes it. */
    public static final String CAVE = "cave";
    /** The healer's short tales a room may open on entering (#773): the value of its {@code tale} property. */
    public static final String TALE_WITCH = "witch", TALE_FIRE = "fire";
    static final String MARKERS = "Rooms", ROOM = "Room", ROOM_START = "RoomStart", ROOM_EXIT = "RoomExit";
    private static final Set<String> TYPES = Set.of(ROOM, ROOM_START, ROOM_EXIT, SIDE_ROOM, DECOY_PORTAL, DECOY_START, RETURN_PORTAL);
    public final List<Room> rooms;
    /** How many of {@link #rooms} are the level's straight list; the rest are side rooms. */
    public final int linearCount;
    public final List<Decoy> decoys;
    /** The {@code RoomExit} of the last room, which ends the level and is no way to a next room. */
    final TiledObject levelEnd;

    /** The rooms of {@code route} in play order, then {@code caves}; {@code places} says where the level names each of these maps, for an error. */
    RoomLayout(List<TiledMapData> route, List<TiledMapData> caves, List<String> places) {
        List<Room> result = new ArrayList<>();
        List<Decoy> found = new ArrayList<>();
        Set<String> tales = new HashSet<>(), sides = new HashSet<>();
        for (TiledMapData cave : caves) for (TiledObject marker : cave.layer(MARKERS)) if (SIDE_ROOM.equals(marker.type)) sides.add(marker.name);
        linearCount = route.size();
        TiledObject end = null;
        for (int i = 0; i < linearCount + caves.size(); i++) {
            boolean side = i >= linearCount;
            TiledMapData map = side ? caves.get(i - linearCount) : route.get(i);
            try {
                Room room = room(map, side, i == linearCount - 1, sides);
                if (side) found.add(decoy(map, room, i, route, result, found));
                if (!room.tale().isEmpty() && i == 0)
                    throw new IllegalArgumentException("The first room cannot open on a tale (it plays before the level starts): " + room.id());
                if (!room.tale().isEmpty() && !tales.add(room.tale()))
                    throw new IllegalArgumentException("Tale '" + room.tale() + "' is on two rooms, second is " + room.id());
                if (i == linearCount - 1) end = matching(map, ROOM_EXIT, room.id());
                result.add(room);
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException(places.get(i) + ": " + map.path + ": " + e.getMessage(), e);
            }
        }
        levelEnd = end;
        rooms = List.copyOf(result);
        decoys = List.copyOf(found);
    }

    /** The one room of a map; the {@code last} of the route has no exit to a next room. {@code sides} are the names of the level's side rooms. */
    private static Room room(TiledMapData map, boolean side, boolean last, Set<String> sides) {
        String type = side ? SIDE_ROOM : ROOM;
        TiledObject marker = null;
        for (TiledObject o : map.layer(MARKERS)) {
            if (!TYPES.contains(o.type)) throw new IllegalArgumentException("Unknown room marker: " + o.type);
            if (!ROOM.equals(o.type) && !SIDE_ROOM.equals(o.type)) continue;
            if (marker != null || !type.equals(o.type)) throw new IllegalArgumentException("A map needs one " + type + " marker and no other, it holds the " + o.type + " " + o.name);
            marker = o;
        }
        if (marker == null) throw new IllegalArgumentException("A map needs one " + type + " marker, it holds none");
        if (marker.name.isEmpty()) throw new IllegalArgumentException("A room needs a name");
        if (!side && marker.propBool(CAVE, false)) throw new IllegalArgumentException("Only a side room can be a cave: " + marker.name);
        for (TiledObject o : map.layer(MARKERS)) {
            boolean outside = DECOY_PORTAL.equals(o.type) || DECOY_START.equals(o.type);
            if (outside ? side || !sides.contains(o.name) : RETURN_PORTAL.equals(o.type) && !side)
                throw new IllegalArgumentException(o.type + " '" + o.name + "' names no side room");
            if (!outside && !o.name.equals(marker.name)) throw new IllegalArgumentException("Orphan room marker: " + o.name);
        }
        Rectangle bounds = rect(marker);
        if (bounds.width <= 0 || bounds.height <= 0 || bounds.x < 0 || bounds.y < 0
            || bounds.x + bounds.width > map.widthPx() || bounds.y + bounds.height > map.heightPx())
            throw new IllegalArgumentException("Invalid room bounds: " + marker.name);
        TiledObject start = matching(map, ROOM_START, marker.name), exit = matching(map, ROOM_EXIT, marker.name);
        if (!bounds.contains(start.x, start.y) || exit.width <= 0 || exit.height <= 0 || !bounds.contains(rect(exit)))
            throw new IllegalArgumentException("Entrance/exit outside room: " + marker.name);
        boolean dormant = exit.propBool("dormant", false);
        if (dormant && side) throw new IllegalArgumentException("A side room's portal back cannot be dormant: " + marker.name);
        if (dormant && last) throw new IllegalArgumentException("The last room's exit ends the level and cannot be dormant: " + marker.name);
        Vector2 entrance = new Vector2(start.x, start.y);
        if (side) return new Room(marker.name, bounds, entrance, rect(exit), 0, "", true, -1, false, marker.propBool(CAVE, false));
        return new Room(marker.name, bounds, entrance, last ? null : rect(exit), Math.max(0, (int) marker.propFloat("leaves", 0)), tale(marker), false, last ? -1 : exit.id, dormant);
    }

    /** The decoy portal of the side room {@code cave}, the {@code index}th of the level: it and its start lie in one room of the route. */
    private static Decoy decoy(TiledMapData side, Room cave, int index, List<TiledMapData> route, List<Room> rooms, List<Decoy> others) {
        String name = cave.id();
        int longRoom = 0;
        while (longRoom < route.size() && all(route.get(longRoom), DECOY_PORTAL, name).isEmpty()) longRoom++;
        if (longRoom == route.size()) throw new IllegalArgumentException("Expected one " + DECOY_PORTAL + " for " + name);
        Rectangle bounds = rooms.get(longRoom).bounds(), rect = rect(matching(route.get(longRoom), DECOY_PORTAL, name)), back = rect(matching(side, RETURN_PORTAL, name));
        TiledObject start = matching(route.get(longRoom), DECOY_START, name);
        if (rect.width <= 0 || rect.height <= 0) throw new IllegalArgumentException("A decoy portal needs a size: " + name);
        if (back.width <= 0 || back.height <= 0 || !cave.bounds().contains(back))
            throw new IllegalArgumentException("The return portal of " + name + " needs a size and must lie inside the side room");
        if (!bounds.contains(rect)) throw new IllegalArgumentException("The decoy portal of " + name + " must lie inside one long room");
        if (!bounds.contains(start.x, start.y)) throw new IllegalArgumentException("The decoy start of " + name + " must lie inside the long room of its decoy");
        for (Decoy other : others) if (other.longRoom() == longRoom)
            throw new IllegalArgumentException("Room " + rooms.get(longRoom).id() + " holds two decoy portals: " + other.side() + " and " + name);
        return new Decoy(name, rect, new Vector2(start.x, start.y), longRoom, index, back);
    }

    private static String tale(TiledObject marker) {
        String tale = marker.prop("tale", "");
        if (!tale.isEmpty() && !TALE_WITCH.equals(tale) && !TALE_FIRE.equals(tale))
            throw new IllegalArgumentException("Unknown tale '" + tale + "' on room " + marker.name);
        return tale;
    }
    /** The decoy portal that sits in room {@code index}, or null. One long room holds at most one. */
    public Decoy decoyIn(int index) {
        for (int i = 0; i < decoys.size(); i++) if (decoys.get(i).longRoom() == index) return decoys.get(i); // an index loop: this runs every frame (no iterator)
        return null;
    }
    /** The decoy that leads to the side room {@code index}, or null. */
    public Decoy decoyTo(int index) {
        for (int i = 0; i < decoys.size(); i++) if (decoys.get(i).sideRoom() == index) return decoys.get(i);
        return null;
    }
    public Decoy decoyNamed(String side) {
        for (Decoy d : decoys) if (d.side().equals(side)) return d;
        return null;
    }
    public boolean isSide(int index) { return index >= linearCount; }
    static Rectangle rect(TiledObject o) { return new Rectangle(o.x, o.y, o.width, o.height); }
    private static List<TiledObject> all(TiledMapData map, String type, String name) {
        return map.layer(MARKERS).stream().filter(o -> type.equals(o.type) && name.equals(o.name)).toList();
    }
    private static TiledObject matching(TiledMapData map, String type, String name) {
        List<TiledObject> matches = all(map, type, name);
        if (matches.size() != 1) throw new IllegalArgumentException("Expected one " + type + " for " + name);
        return matches.get(0);
    }
}
