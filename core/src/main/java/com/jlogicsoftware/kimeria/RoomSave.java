package com.jlogicsoftware.kimeria;

import com.jlogicsoftware.kimeria.entity.items.ItemType;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * What the save knows about the room the hero last entered (D226): the state a death in that room goes back to, so Continue opens the
 * room as that death would. It is one text value ({@link Settings#KEY_ROOM_SAVE}), so it is written and read whole: one that does not
 * parse is no room save at all, and Continue starts the level instead.
 *
 * @param level the level's name; a save whose level is not the saved next level is stale
 * @param room the room's name, empty for the level's start
 * @param levelCoins the coins held when the level began, and {@code levelAmmo} the fireballs: what Restart Level goes back to
 * @param coins the coins held as the room was entered, and {@code ammo} the fireballs: what a death in it goes back to
 * @param healerMet the healer has been met in this level, so the next meeting is a return visit
 * @param elixir the boss elixir is paid for and drunk
 * @param taken the secured pickups of this level, by map object id: never collectable again
 * @param defeated the killed monsters of the rooms left behind, by map object id
 * @param pickups the ingredients held from any level, those the elixir took among them, and the lore pages found in this level
 */
public record RoomSave(String level, String room, int levelCoins, int coins, int levelAmmo, int ammo, boolean healerMet, boolean elixir,
                       Set<Integer> taken, Set<Integer> defeated, List<ArtifactInventory.Pickup> pickups) {
    /** The first field; a value written by a later, different format is not read. */
    private static final String FORMAT = "1";
    private static final String FIELD = "|", ITEM = ",", PART = ":";
    private static final int FIELDS = 12, PARTS = 4, TYPE = 2, PAGE = 3;
    private static final String YES = "1", NO = "0";

    /** The room save of a level that has just begun, with nothing of its own done yet. */
    public static RoomSave levelStart(String level, int coins, int ammo, List<ArtifactInventory.Pickup> secured) {
        return new RoomSave(level, "", coins, coins, ammo, ammo, false, false, Set.of(), Set.of(), secured);
    }

    /** The ingredients brought from earlier levels: what Restart Level keeps. */
    public List<ArtifactInventory.Pickup> earlierPickups() {
        return pickups.stream().filter(p -> !p.level().equals(level)).toList();
    }

    /** The ingredients and pages found in this level. */
    public List<ArtifactInventory.Pickup> levelPickups() {
        return pickups.stream().filter(p -> p.level().equals(level)).toList();
    }

    public String encode() {
        StringBuilder items = new StringBuilder();
        for (ArtifactInventory.Pickup p : pickups) {
            if (p.type() == ItemType.PAGE && !p.level().equals(level)) continue; // an earlier level's page is in the tale mask
            if (items.length() > 0) items.append(ITEM);
            items.append(p.level()).append(PART).append(p.objectId()).append(PART).append(p.type().name()).append(PART).append(p.page());
        }
        return String.join(FIELD, FORMAT, level, room, String.valueOf(levelCoins), String.valueOf(coins), String.valueOf(levelAmmo),
            String.valueOf(ammo), healerMet ? YES : NO, elixir ? YES : NO, ids(taken), ids(defeated), items.toString());
    }

    /** The room save {@code text} holds, or null when it is not one. */
    public static RoomSave decode(String text) {
        if (text == null) return null;
        List<String> f = split(text, FIELD);
        if (f.size() != FIELDS || !FORMAT.equals(f.get(0)) || f.get(1).isEmpty()) return null;
        try {
            int i = 1;
            return new RoomSave(f.get(i++), f.get(i++), count(f.get(i++), Integer.MAX_VALUE), count(f.get(i++), Integer.MAX_VALUE),
                count(f.get(i++), RangedStock.CAPACITY), count(f.get(i++), RangedStock.CAPACITY), flag(f.get(i++)), flag(f.get(i++)),
                readIds(f.get(i++)), readIds(f.get(i++)), readPickups(f.get(i)));
        } catch (IllegalArgumentException malformed) { // NumberFormatException and an unknown item type among them
            return null;
        }
    }

    private static String ids(Collection<Integer> ids) {
        StringBuilder out = new StringBuilder();
        ids.stream().sorted().forEach(id -> out.append(out.length() == 0 ? "" : ITEM).append(id));
        return out.toString();
    }

    private static Set<Integer> readIds(String text) {
        Set<Integer> out = new LinkedHashSet<>();
        if (!text.isEmpty()) for (String id : split(text, ITEM)) out.add(Integer.parseInt(id));
        return Set.copyOf(out);
    }

    private static List<ArtifactInventory.Pickup> readPickups(String text) {
        List<ArtifactInventory.Pickup> out = new ArrayList<>();
        if (!text.isEmpty()) for (String item : split(text, ITEM)) {
            List<String> p = split(item, PART);
            if (p.size() != PARTS || p.get(0).isEmpty()) throw new IllegalArgumentException("Not a pickup: " + item);
            ItemType type = ItemType.valueOf(p.get(TYPE));
            int page = count(p.get(PAGE), ItemType.PAGE_COUNT);
            if (type == ItemType.COIN || (type == ItemType.PAGE) != (page > 0)) throw new IllegalArgumentException("Not a pickup: " + item);
            out.add(new ArtifactInventory.Pickup(p.get(0), Integer.parseInt(p.get(1)), type, page));
        }
        return List.copyOf(out);
    }

    private static int count(String text, int most) {
        int value = Integer.parseInt(text);
        if (value < 0 || value > most) throw new IllegalArgumentException("Out of range: " + text);
        return value;
    }

    private static boolean flag(String text) {
        if (!YES.equals(text) && !NO.equals(text)) throw new IllegalArgumentException("Not a flag: " + text);
        return YES.equals(text);
    }

    /** {@code String.split} without a regular expression, keeping empty parts. */
    private static List<String> split(String text, String separator) {
        List<String> out = new ArrayList<>();
        int from = 0;
        for (int at; (at = text.indexOf(separator, from)) >= 0; from = at + separator.length()) out.add(text.substring(from, at));
        out.add(text.substring(from));
        return out;
    }
}
