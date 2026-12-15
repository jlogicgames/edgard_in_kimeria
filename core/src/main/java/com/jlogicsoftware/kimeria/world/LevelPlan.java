package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.tiled.TiledMapData;
import com.jlogicsoftware.kimeria.tiled.TiledObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * A level as its files describe it (#977): its rooms in play order, each with its own map, what its healer asks, and the world's shared backdrop.
 *
 * <p>The list {@code tiles/<level>.level} has one line per room, {@code room <name>}, and {@code property <name> <value>} lines for the healer
 * ({@link #PROPERTIES}); {@code #} starts a comment. A room is the map {@code tiles/<world>/<name>.tmx} from x 0, the world being the level's name
 * without its number ({@code forest-4} is in {@code forest}). The list names no cave: the room's {@code DecoyPortal} does. {@code backdrop.tmx} of
 * that folder holds the distant layers every room looks at from its {@code backdropx}. Without a list, {@code tiles/<level>.tmx} is the whole level,
 * its rooms side by side (the Forest's levels that are not split yet) or a single one. Load time only: it allocates.
 */
public final class LevelPlan {
    static final String TILES = "tiles/", MAP = ".tmx", LIST = ".level", BACKDROP = "backdrop";
    /** What a level may set, in its list or as map properties of a long map. */
    static final Set<String> PROPERTIES = Set.of("healerBeforeBoss", "ingredients", "coinPrice");
    private static final int NAME_WORD = 1, VALUE_WORD = 2;

    public final Map<String, String> properties;
    /** The map with the distant layers, the flat colour behind them and the wind: the world's backdrop, or the long map itself. */
    public final TiledMapData world;
    public final RoomLayout layout;
    /** The rooms of {@link #layout}, each with its own objects, under the same indices. */
    public final List<RoomMap> rooms;

    private LevelPlan(Map<String, String> properties, TiledMapData world, RoomLayout layout) {
        this.properties = properties;
        this.world = world;
        this.layout = layout;
        List<RoomMap> all = new ArrayList<>();
        for (int i = 0; i < layout.rooms.size(); i++) all.add(new RoomMap(layout, i));
        rooms = List.copyOf(all);
    }

    public static LevelPlan load(Assets assets, String level) {
        FileHandle list = Gdx.files.internal(TILES + level + LIST);
        String longMap = TILES + level + MAP;
        if (!list.exists()) return of(TiledMapData.load(longMap, assets));
        if (Gdx.files.internal(longMap).exists()) throw new IllegalArgumentException("Level " + level + " has both a list of rooms and one long map");
        int number = level.lastIndexOf('-');
        String folder = TILES + (number < 0 ? level : level.substring(0, number)) + "/";
        Map<String, String> properties = new HashMap<>();
        List<TiledMapData> maps = new ArrayList<>(), caves = new ArrayList<>();
        Set<String> names = new HashSet<>();
        String[] lines = list.readString("UTF-8").split("\n");
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].trim(), where = level + LIST + ", line " + (i + 1);
            if (line.isEmpty() || line.startsWith("#")) continue;
            String[] words = line.split("\\s+", VALUE_WORD + 1);
            if ("property".equals(words[0]) && words.length > VALUE_WORD) {
                if (!PROPERTIES.contains(words[NAME_WORD])) throw new IllegalArgumentException(where + ": a level has no property " + words[NAME_WORD]);
                properties.put(words[NAME_WORD], words[VALUE_WORD]);
            } else if ("room".equals(words[0]) && words.length == VALUE_WORD) {
                TiledMapData room = room(assets, folder, words[NAME_WORD], RoomLayout.ROOM, names, where);
                maps.add(room);
                for (TiledObject portal : room.layer(RoomLayout.MARKERS))
                    if (RoomLayout.DECOY_PORTAL.equals(portal.type)) caves.add(room(assets, folder, portal.name, RoomLayout.SIDE_ROOM, names, "The decoy portal in " + words[NAME_WORD]));
            } else throw new IllegalArgumentException(where + ": expected 'property <name> <value>' or 'room <name>', got '" + line + "'");
        }
        maps.addAll(caves);
        return new LevelPlan(Map.copyOf(properties), TiledMapData.load(folder + BACKDROP + MAP, assets), RoomLayout.listed(maps));
    }

    /** A level that is one map, its rooms side by side or a single one. */
    public static LevelPlan of(TiledMapData map) { return new LevelPlan(Map.copyOf(map.properties), map, new RoomLayout(map)); }

    /** The map of one room or cave, named by {@code where}: it exists, is used once and holds that one room. */
    private static TiledMapData room(Assets assets, String folder, String name, String type, Set<String> names, String where) {
        String path = folder + name + MAP;
        if (!names.add(name)) throw new IllegalArgumentException(where + ": the room " + name + " is named twice");
        if (!Gdx.files.internal(path).exists()) throw new IllegalArgumentException(where + ": there is no map " + path);
        TiledMapData map = TiledMapData.load(path, assets);
        int found = 0;
        for (TiledObject marker : map.layer(RoomLayout.MARKERS)) {
            if (!RoomLayout.ROOM.equals(marker.type) && !RoomLayout.SIDE_ROOM.equals(marker.type)) continue;
            if (!type.equals(marker.type) || !name.equals(marker.name)) throw new IllegalArgumentException(where + ": " + path + " holds the " + marker.type + " " + marker.name + ", not the " + type + " " + name);
            found++;
        }
        if (found != 1) throw new IllegalArgumentException(where + ": " + path + " needs one " + type + " marker, found " + found);
        ParallaxRenderer.refuseACaveWithoutRock(map);
        return map;
    }
}
