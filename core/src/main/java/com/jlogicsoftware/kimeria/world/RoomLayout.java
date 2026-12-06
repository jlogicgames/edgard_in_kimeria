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
 * Ordered, non-overlapping rooms. Coordinates include Tiled layer offsets.
 *
 * <p>The first {@link #linearCount} rooms are the level's straight list, each with one {@code RoomExit} but the last. After them come the one-screen
 * <b>side rooms</b> of the decoy portals (D205, #854): marked {@code SideRoom} and given a {@code RoomStart} and a {@code RoomExit} (the portal back) of
 * the same name; they sit in {@link #rooms} so every lookup by index keeps working, but are never reached by "the next room". Each side room is
 * the target of exactly one {@code DecoyPortal}, a rectangle in a long room, and of one {@code DecoyStart}, the point beside it where the hero stands
 * on return and on Continue, both named after the side room. A side room also carries one {@code ReturnPortal}, the rectangle where its way back grows after 15 deaths
 * in a row (#872, {@link SideRoomReturn}), named after it too.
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
    public final List<Room> rooms;
    /** How many of {@link #rooms} are the level's straight list; the rest are side rooms. */
    public final int linearCount;
    public final List<Decoy> decoys;
    public RoomLayout(TiledMapData map) {
        List<TiledObject> markers = map.layer("Rooms");
        List<Room> result = new ArrayList<>();
        Set<String> ids = new HashSet<>(), tales = new HashSet<>();
        for (TiledObject marker : markers) {
            if (!Set.of("Room", "RoomStart", "RoomExit", SIDE_ROOM, DECOY_PORTAL, DECOY_START, RETURN_PORTAL).contains(marker.type))
                throw new IllegalArgumentException("Unknown room marker: " + marker.type);
            if (!SIDE_ROOM.equals(marker.type) && marker.propBool(CAVE, false))
                throw new IllegalArgumentException("Only a side room can be a cave: " + marker.name);
            if (!"Room".equals(marker.type)) continue;
            if (marker.name.isEmpty() || !ids.add(marker.name))
                throw new IllegalArgumentException("Room needs a unique name: " + marker.name);
            Rectangle bounds = rect(marker);
            if (bounds.width <= 0 || bounds.height <= 0 || bounds.x < 0 || bounds.y < 0
                || bounds.x + bounds.width > map.widthPx() || bounds.y + bounds.height > map.heightPx())
                throw new IllegalArgumentException("Invalid room bounds: " + marker.name);
            for (Room room : result) if (room.bounds.overlaps(bounds))
                throw new IllegalArgumentException("Overlapping rooms: " + marker.name);
            String tale = tale(marker);
            if (!tale.isEmpty() && result.isEmpty())
                throw new IllegalArgumentException("The first room cannot open on a tale (it plays before the level starts): " + marker.name);
            if (!tale.isEmpty() && !tales.add(tale))
                throw new IllegalArgumentException("Tale '" + tale + "' is on two rooms, second is " + marker.name);
            TiledObject start = matching(markers, "RoomStart", marker.name, true);
            TiledObject exit = matching(markers, "RoomExit", marker.name, false);
            if (!bounds.contains(start.x, start.y) || (exit != null
                && (exit.width <= 0 || exit.height <= 0 || !bounds.contains(rect(exit)))))
                throw new IllegalArgumentException("Entrance/exit outside room: " + marker.name);
            result.add(new Room(marker.name, bounds, new Vector2(start.x, start.y), exit == null ? null : rect(exit),
                Math.max(0, (int) marker.propFloat("leaves", 0)), tale, false, exit == null ? -1 : exit.id, exit != null && exit.propBool("dormant", false)));
        }
        if (result.isEmpty()) {
            if (!markers.isEmpty()) throw new IllegalArgumentException("Room markers without rooms");
            TiledObject player = map.layer("SpawnPoints").stream().filter(o -> "Player".equals(o.type)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Level needs a Player spawn"));
            result.add(new Room("level", new Rectangle(0, 0, map.widthPx(), map.heightPx()), new Vector2(player.x, player.y), null));
        } else {
            for (int i = 0; i < result.size(); i++) {
                if ((i < result.size() - 1) != (result.get(i).exit != null))
                    throw new IllegalArgumentException("Every room except the last needs RoomExit");
            }
        }
        linearCount = result.size();
        List<Decoy> found = new ArrayList<>();
        Set<String> sideNames = new HashSet<>();
        for (TiledObject marker : markers) {
            if (!SIDE_ROOM.equals(marker.type)) continue;
            if (marker.name.isEmpty() || !ids.add(marker.name))
                throw new IllegalArgumentException("A side room needs a name no other room has: " + marker.name);
            Rectangle bounds = rect(marker);
            if (bounds.width <= 0 || bounds.height <= 0 || bounds.x < 0 || bounds.y < 0
                || bounds.x + bounds.width > map.widthPx() || bounds.y + bounds.height > map.heightPx())
                throw new IllegalArgumentException("Invalid side room bounds: " + marker.name);
            for (Room room : result) if (room.bounds.overlaps(bounds))
                throw new IllegalArgumentException("Overlapping rooms: " + marker.name);
            TiledObject start = matching(markers, "RoomStart", marker.name, true);
            TiledObject exit = matching(markers, "RoomExit", marker.name, true);
            if (exit.propBool("dormant", false)) throw new IllegalArgumentException("A side room's portal back cannot be dormant: " + marker.name);
            if (!bounds.contains(start.x, start.y) || exit.width <= 0 || exit.height <= 0 || !bounds.contains(rect(exit)))
                throw new IllegalArgumentException("Entrance/exit outside side room: " + marker.name);
            TiledObject decoy = matching(markers, DECOY_PORTAL, marker.name, true), decoyStart = matching(markers, DECOY_START, marker.name, true);
            if (decoy.width <= 0 || decoy.height <= 0)
                throw new IllegalArgumentException("A decoy portal needs a size: " + marker.name);
            Rectangle back = rect(matching(markers, RETURN_PORTAL, marker.name, true));
            if (back.width <= 0 || back.height <= 0 || !bounds.contains(back))
                throw new IllegalArgumentException("The return portal of " + marker.name + " needs a size and must lie inside the side room");
            int longRoom = -1;
            for (int i = 0; i < linearCount; i++) if (result.get(i).bounds.contains(rect(decoy))) longRoom = i;
            if (longRoom < 0) throw new IllegalArgumentException("The decoy portal of " + marker.name + " must lie inside one long room");
            if (!result.get(longRoom).bounds.contains(decoyStart.x, decoyStart.y))
                throw new IllegalArgumentException("The decoy start of " + marker.name + " must lie inside the long room of its decoy");
            for (Decoy other : found) if (other.longRoom() == longRoom)
                throw new IllegalArgumentException("Room " + result.get(longRoom).id + " holds two decoy portals: " + other.side() + " and " + marker.name);
            sideNames.add(marker.name);
            result.add(new Room(marker.name, bounds, new Vector2(start.x, start.y), rect(exit), 0, "", true, -1, false, marker.propBool(CAVE, false)));
            found.add(new Decoy(marker.name, rect(decoy), new Vector2(decoyStart.x, decoyStart.y), longRoom, result.size() - 1, back));
        }
        for (TiledObject marker : markers) if (!ids.contains(marker.name))
            throw new IllegalArgumentException("Orphan room marker: " + marker.name);
        for (TiledObject marker : markers) if ((DECOY_PORTAL.equals(marker.type) || DECOY_START.equals(marker.type) || RETURN_PORTAL.equals(marker.type)) && !sideNames.contains(marker.name))
            throw new IllegalArgumentException(marker.type + " '" + marker.name + "' names no side room");
        rooms = List.copyOf(result);
        decoys = List.copyOf(found);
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
    public int owner(TiledObject object) {
        float x = object.x + object.width / 2, y = object.y + object.height / 2;
        for (int i = 0; i < rooms.size(); i++) {
            Rectangle b = rooms.get(i).bounds;
            if (x >= b.x && x < b.x + b.width && y >= b.y && y < b.y + b.height) return i;
        }
        throw new IllegalArgumentException("Object outside rooms: " + object.id);
    }
    private static Rectangle rect(TiledObject o) { return new Rectangle(o.x, o.y, o.width, o.height); }
    private static TiledObject matching(List<TiledObject> markers, String type, String name, boolean required) {
        List<TiledObject> matches = markers.stream().filter(o -> type.equals(o.type) && name.equals(o.name)).toList();
        if (matches.size() > 1 || (required && matches.isEmpty()))
            throw new IllegalArgumentException("Expected one " + type + " for " + name);
        return matches.isEmpty() ? null : matches.get(0);
    }
}
