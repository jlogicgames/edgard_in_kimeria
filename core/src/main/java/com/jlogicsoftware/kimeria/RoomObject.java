package com.jlogicsoftware.kimeria;

/**
 * An object of a map as the run and its save remember it (D286): the room's name, unique in the game, and the object's Tiled id, unique in that room only.
 * Written {@code room/id}.
 */
public record RoomObject(String room, int id) implements Comparable<RoomObject> {
    private static final char SEPARATOR = '/';

    @Override public int compareTo(RoomObject other) {
        int byRoom = room.compareTo(other.room);
        return byRoom != 0 ? byRoom : Integer.compare(id, other.id);
    }

    @Override public String toString() { return room + SEPARATOR + id; }

    /** The object {@link #toString} wrote; IllegalArgumentException for anything else. */
    static RoomObject parse(String text) {
        int at = text.lastIndexOf(SEPARATOR);
        if (at <= 0) throw new IllegalArgumentException("Not a room and an object id: " + text);
        int id = Integer.parseInt(text.substring(at + 1));
        if (id < 0) throw new IllegalArgumentException("Not an object id: " + text);
        return new RoomObject(text.substring(0, at), id);
    }
}
