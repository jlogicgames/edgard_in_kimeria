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
 * @param taken the secured pickups of this level, by room and map object id: never collectable again
 * @param defeated the killed monsters of the rooms left behind, likewise
 * @param pickups the ingredients held from any level, those the elixir took among them, and the lore pages found in this level
 * @param earlier what the run remembers of the levels it has left (#959): {@code level:room/id} for each coin taken there, {@code level:n} for a level
 *                that was recorded at all, {@code level:h<price>} for the healer met in it. Only with this can the healer's way back lead into an earlier
 *                level without a coin being taken twice; a level with no {@code :n} mark is never gone back to
 */
public record RoomSave(String level, String room, int levelCoins, int coins, int levelAmmo, int ammo, boolean healerMet, boolean elixir,
                       Set<RoomObject> taken, Set<RoomObject> defeated, List<ArtifactInventory.Pickup> pickups, Set<String> earlier) {
    /** The first field; a value written by a later, different format is not read. */
    private static final String FORMAT = "2";
    private static final String FIELD = "|", ITEM = ",", PART = ":";
    private static final int FIELDS = 12, FIELDS_WITH_MEMORY = 13, PARTS = 4, TYPE = 2, PAGE = 3;
    /** The marks of {@link #earlier}: a level recorded, and the healer met (followed by the price). */
    public static final String RECORDED = "n", HEALER = "h";
    private static final String YES = "1", NO = "0";

    /** A room save that remembers nothing of earlier levels. */
    public RoomSave(String level, String room, int levelCoins, int coins, int levelAmmo, int ammo, boolean healerMet, boolean elixir,
                    Set<RoomObject> taken, Set<RoomObject> defeated, List<ArtifactInventory.Pickup> pickups) {
        this(level, room, levelCoins, coins, levelAmmo, ammo, healerMet, elixir, taken, defeated, pickups, Set.of());
    }

    /** The room save of a level that has just begun, with nothing of its own done yet. */
    public static RoomSave levelStart(String level, int coins, int ammo, List<ArtifactInventory.Pickup> secured) {
        return levelStart(level, coins, ammo, secured, Set.of());
    }

    public static RoomSave levelStart(String level, int coins, int ammo, List<ArtifactInventory.Pickup> secured, Set<String> earlier) {
        return new RoomSave(level, "", coins, coins, ammo, ammo, false, false, Set.of(), Set.of(), secured, earlier);
    }

    /** The coins the run took in {@code level} on a visit it has left. */
    public Set<RoomObject> coinsOf(String level) {
        Set<RoomObject> out = new LinkedHashSet<>();
        for (String token : earlier) {
            int at = token.indexOf(PART);
            String what = token.substring(at + 1);
            if (token.substring(0, at).equals(level) && !isMark(what)) out.add(RoomObject.parse(what));
        }
        return Set.copyOf(out);
    }

    /** The run remembers {@code level}: its coins taken are known, so a way back may lead into it. */
    public boolean recorded(String level) { return earlier.contains(level + PART + RECORDED); }

    /** The price the healer of {@code level} asked when he was met there, or 0 if he was not. */
    public int healerPrice(String level) {
        for (String token : earlier) {
            int at = token.indexOf(PART);
            if (token.substring(0, at).equals(level) && token.startsWith(HEALER, at + 1)) return Integer.parseInt(token.substring(at + 1 + HEALER.length()));
        }
        return 0;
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
            items.append(p.level()).append(PART).append(p.at()).append(PART).append(p.type().name()).append(PART).append(p.page());
        }
        List<String> fields = new ArrayList<>(List.of(FORMAT, level, room, String.valueOf(levelCoins), String.valueOf(coins), String.valueOf(levelAmmo),
            String.valueOf(ammo), healerMet ? YES : NO, elixir ? YES : NO, written(taken), written(defeated), items.toString()));
        if (!earlier.isEmpty()) fields.add(String.join(ITEM, new java.util.TreeSet<>(earlier))); // the 13th field only when there is something to remember: older text stays as it was
        return String.join(FIELD, fields);
    }

    /** The room save {@code text} holds, or null when it is not one. */
    public static RoomSave decode(String text) {
        if (text == null) return null;
        List<String> f = split(text, FIELD);
        if ((f.size() != FIELDS && f.size() != FIELDS_WITH_MEMORY) || !FORMAT.equals(f.get(0)) || f.get(1).isEmpty()) return null;
        try {
            int i = 1;
            return new RoomSave(f.get(i++), f.get(i++), count(f.get(i++), Integer.MAX_VALUE), count(f.get(i++), Integer.MAX_VALUE),
                count(f.get(i++), RangedStock.CAPACITY), count(f.get(i++), RangedStock.CAPACITY), flag(f.get(i++)), flag(f.get(i++)),
                readObjects(f.get(i++)), readObjects(f.get(i++)), readPickups(f.get(i)), f.size() == FIELDS_WITH_MEMORY ? readEarlier(f.get(FIELDS)) : Set.of());
        } catch (IllegalArgumentException malformed) { // NumberFormatException and an unknown item type among them
            return null;
        }
    }

    private static String written(Collection<RoomObject> objects) {
        StringBuilder out = new StringBuilder();
        objects.stream().sorted().forEach(at -> out.append(out.length() == 0 ? "" : ITEM).append(at));
        return out.toString();
    }

    private static Set<RoomObject> readObjects(String text) {
        Set<RoomObject> out = new LinkedHashSet<>();
        if (!text.isEmpty()) for (String at : split(text, ITEM)) out.add(RoomObject.parse(at));
        return Set.copyOf(out);
    }

    /** A mark of {@link #earlier}, not a coin: a coin names its room and its id. */
    private static boolean isMark(String what) { return what.indexOf('/') < 0; }

    private static Set<String> readEarlier(String text) {
        Set<String> out = new LinkedHashSet<>();
        if (text.isEmpty()) throw new IllegalArgumentException("An empty memory is not written");
        for (String token : split(text, ITEM)) {
            int at = token.indexOf(PART);
            if (at <= 0 || at == token.length() - 1) throw new IllegalArgumentException("Not a memory: " + token);
            String what = token.substring(at + 1);
            if (!isMark(what)) RoomObject.parse(what);
            else if (!RECORDED.equals(what)) count(what.substring(HEALER.length()), Integer.MAX_VALUE);
            out.add(token);
        }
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
            out.add(new ArtifactInventory.Pickup(p.get(0), RoomObject.parse(p.get(1)), type, page));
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
