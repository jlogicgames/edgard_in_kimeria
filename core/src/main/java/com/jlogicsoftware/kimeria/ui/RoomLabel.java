package com.jlogicsoftware.kimeria.ui;

/**
 * The level and room label (#869, D208): a developer string, not localized, drawn in every build so a player can quote where they were:
 * {@code forest-2 | room 5/12 | forest-fork}, {@code forest-2 | side | forest-fork-den} in a side room. The font has no middle dot, so the
 * parts are told apart by a bar. The text is rebuilt only when the level, the room or its place changes, so asking for it every frame
 * concatenates nothing.
 * <p>Under the book it is the location code of a healer scene or a chapter (#1222): the room's label and the scene's name,
 * {@code forest-1 | room 3/12 | forest-tree | chapter}, as one room may tell several scenes. The two stories outside a level have a code of their own.
 */
public final class RoomLabel {
    /** The codes of the stories told outside a level, and the name of a chapter's scene in its room's code. */
    public static final String OPENING = "tale | opening", ENDING = "tale | ending", CHAPTER = "chapter";
    private String level = "", roomId = "";
    private int room = -1, count = -1;
    private boolean side;
    private String text = "";
    private String sceneRoom = "", sceneName = "", sceneText = "";

    /** The label for {@code room} of {@code count} in the straight list of {@code level} (1-based), or the side room {@code roomId}. */
    public String text(String level, int room, int count, boolean side, String roomId) {
        if (this.room == room && this.count == count && this.side == side && this.level.equals(level) && this.roomId.equals(roomId)) return text;
        this.level = level; this.room = room; this.count = count; this.side = side; this.roomId = roomId;
        text = side ? level + " | side | " + roomId : level + " | room " + room + "/" + count + " | " + roomId;
        return text;
    }

    /** The location code of the scene {@code name} told in the room whose label is {@code room}. */
    public String scene(String room, String name) {
        if (sceneRoom.equals(room) && sceneName.equals(name)) return sceneText;
        sceneRoom = room; sceneName = name;
        sceneText = room + " | " + name;
        return sceneText;
    }
}
