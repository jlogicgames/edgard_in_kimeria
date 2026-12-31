package com.jlogicsoftware.kimeria.ui;

/**
 * The level and room label (#869, D208, short since #1252): a developer string, not localized, drawn in every build so a player can quote where
 * they were. {@code f-1-2} is the second room of {@code forest-1}, the second {@code room} line of {@code forest-1.level}; {@code f-1-10-cave} is
 * the cave or wolf den of room 10. The text is rebuilt only when the level, the room or its place changes, so asking for it every frame
 * concatenates nothing.
 * <p>On the book it is the location code of a healer scene or a chapter (#1222): the room's label and the scene's name,
 * {@code f-1-12-chapter}, as one room may tell several scenes. The two stories outside a level have a code of their own.
 */
public final class RoomLabel {
    /** The codes of the stories told outside a level, and the name of a chapter's scene in its room's code. */
    public static final String OPENING = "opening", ENDING = "ending", CHAPTER = "chapter";
    /** What a side room adds to the code of the room it hangs off. A den says it too: "den" is the scene told in the room before it. */
    static final String CAVE = "cave";
    /** The worlds and their short names: Forest and Fortress, Swamp and Steppe begin alike, so only the first world is one letter. */
    private static final String[] WORLDS = {"forest", "swamp", "steppe", "fortress"}, SHORT = {"f", "sw", "st", "ft"};
    private String level = "";
    private int room = -1;
    private boolean side;
    private String text = "";
    private String sceneRoom = "", sceneName = "", sceneText = "";

    /** The label of the {@code room}th room (1-based) in the straight list of {@code level}, or of the {@code side} room that hangs off it. */
    public String text(String level, int room, boolean side) {
        if (this.room == room && this.side == side && this.level.equals(level)) return text;
        this.level = level; this.room = room; this.side = side;
        text = shortLevel(level) + "-" + room + (side ? "-" + CAVE : "");
        return text;
    }

    /** The location code of the scene {@code name} told in the room whose label is {@code room}. */
    public String scene(String room, String name) {
        if (sceneRoom.equals(room) && sceneName.equals(name)) return sceneText;
        sceneRoom = room; sceneName = name;
        sceneText = room + "-" + name;
        return sceneText;
    }

    /** {@code forest-1} as {@code f-1}; a level of a world without a short name keeps its whole name, so no two levels share a code. */
    private static String shortLevel(String level) {
        for (int i = 0; i < WORLDS.length; i++)
            if (level.startsWith(WORLDS[i]) && level.startsWith("-", WORLDS[i].length())) return SHORT[i] + level.substring(WORLDS[i].length());
        return level;
    }
}
