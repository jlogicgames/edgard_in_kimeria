package com.jlogicsoftware.kimeria.ui;

/**
 * The level and room label (#869, D208): a developer string, not localized, drawn in every build so a player can quote where they were:
 * {@code forest-2 | room 5/12 | forest-fork}, {@code forest-2 | side | forest-fork-den} in a side room. The font has no middle dot, so the
 * parts are told apart by a bar. The text is rebuilt only when the level, the room or its place changes, so asking for it every frame
 * concatenates nothing.
 */
public final class RoomLabel {
    private String level = "", roomId = "";
    private int room = -1, count = -1;
    private boolean side;
    private String text = "";

    /** The label for {@code room} of {@code count} in the straight list of {@code level} (1-based), or the side room {@code roomId}. */
    public String text(String level, int room, int count, boolean side, String roomId) {
        if (this.room == room && this.count == count && this.side == side && this.level.equals(level) && this.roomId.equals(roomId)) return text;
        this.level = level; this.room = room; this.count = count; this.side = side; this.roomId = roomId;
        text = side ? level + " | side | " + roomId : level + " | room " + room + "/" + count + " | " + roomId;
        return text;
    }
}
