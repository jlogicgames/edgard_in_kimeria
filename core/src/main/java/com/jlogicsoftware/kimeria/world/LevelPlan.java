package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.ChapterSeam;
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
 * without its number ({@code forest-4} is in {@code forest}). The list names no cave: the room's {@code DecoyPortal} (or a den's {@code DenPit}, #995) does. {@code backdrop.tmx} of
 * that folder holds the distant layers every room looks at from its {@code backdropx}. Load time only: it allocates.
 */
public final class LevelPlan {
    static final String TILES = "tiles/", MAP = ".tmx", LIST = ".level", BACKDROP = "backdrop";
    /** What a level may set, in its list. */
    static final Set<String> PROPERTIES = Set.of(LevelFacts.HEALER, LevelFacts.INGREDIENTS, LevelFacts.COIN_PRICE, LevelFacts.FIREBALL_PRICE);
    private static final int NAME_WORD = 1, VALUE_WORD = 2;

    public final Map<String, String> properties;
    /** The world's backdrop: the distant layers, the flat colour behind them and the wind. */
    public final TiledMapData world;
    public final RoomLayout layout;
    /** The rooms of {@link #layout}, each with its own objects, under the same indices. */
    public final List<RoomMap> rooms;

    private final List<TiledMapData> route, caves;
    private final List<String> places;

    private LevelPlan(Map<String, String> properties, TiledMapData world, List<TiledMapData> route, List<TiledMapData> caves, List<String> places) {
        this.properties = properties;
        this.world = world;
        this.route = route;
        this.caves = caves;
        this.places = places;
        layout = new RoomLayout(route, caves, places);
        List<RoomMap> all = new ArrayList<>();
        for (int i = 0; i < layout.rooms.size(); i++) all.add(new RoomMap(layout, i, i < route.size() ? route.get(i) : caves.get(i - route.size())));
        rooms = List.copyOf(all);
    }

    /** The same plan over copies of its maps (#1119): a test that builds a level of one plan again and again parses it once and gives each level maps it may change. Load time only: it allocates. */
    public LevelPlan copy() {
        List<TiledMapData> route = new ArrayList<>(), caves = new ArrayList<>();
        for (TiledMapData map : this.route) route.add(map.copy());
        for (TiledMapData map : this.caves) caves.add(map.copy());
        return new LevelPlan(properties, world.copy(), route, caves, places);
    }

    public static LevelPlan load(Assets assets, String level) {
        FileHandle list = Gdx.files.internal(TILES + level + LIST);
        if (!list.exists()) throw new IllegalArgumentException("There is no level " + list.path());
        String folder = TILES + level.replaceFirst("-\\d+$", "") + "/";
        Map<String, String> properties = new HashMap<>();
        List<TiledMapData> maps = new ArrayList<>(), caves = new ArrayList<>();
        List<String> places = new ArrayList<>(), cavePlaces = new ArrayList<>();
        Set<String> names = new HashSet<>();
        String[] lines = list.readString("UTF-8").split("\n");
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].trim(), where = level + LIST + ", line " + (i + 1);
            if (line.isEmpty() || line.startsWith("#")) continue;
            String[] words = line.split("\\s+", VALUE_WORD + 1);
            if ("property".equals(words[0]) && words.length > VALUE_WORD) {
                check(words[NAME_WORD], words[VALUE_WORD], where);
                if (properties.put(words[NAME_WORD], words[VALUE_WORD]) != null) throw new IllegalArgumentException(where + ": the property " + words[NAME_WORD] + " is set twice");
            } else if ("room".equals(words[0]) && words.length == VALUE_WORD) {
                TiledMapData room = room(assets, folder, words[NAME_WORD], names, where);
                maps.add(room);
                places.add(where);
                for (TiledObject portal : room.layer(RoomLayout.MARKERS)) {
                    if (!RoomLayout.DECOY_PORTAL.equals(portal.type) && !RoomLayout.DEN_PIT.equals(portal.type)) continue;
                    String portalPlace = where + ", the decoy portal in " + words[NAME_WORD];
                    caves.add(room(assets, folder, portal.name, names, portalPlace));
                    cavePlaces.add(portalPlace);
                }
            } else throw new IllegalArgumentException(where + ": expected 'property <name> <value>' or 'room <name>', got '" + line + "'");
        }
        if (maps.isEmpty()) throw new IllegalArgumentException(level + LIST + " lists no room");
        if (ChapterSeam.of(level) == null) refuseChapter(level, maps);
        places.addAll(cavePlaces);
        return new LevelPlan(Map.copyOf(properties), TiledMapData.load(folder + BACKDROP + MAP, assets), maps, caves, places);
    }

    private static void refuseChapter(String level, List<TiledMapData> maps) {
        for (TiledMapData map : maps)
            for (TiledObject marker : map.layer(RoomLayout.MARKERS))
                if (RoomLayout.TALE_CHAPTER.equals(marker.prop("tale", "")))
                    throw new IllegalArgumentException(level + LIST + ": the room " + marker.name + " tells a chapter, and " + level + " has none");
    }

    private static void check(String property, String value, String where) {
        try {
            LevelFacts.check(property, value);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(where + ": " + e.getMessage(), e);
        }
    }

    /** The map of one room or cave, named by {@code where}: it exists, is used once, is named after its room and uses no object id twice. */
    private static TiledMapData room(Assets assets, String folder, String name, Set<String> names, String where) {
        String path = folder + name + MAP;
        if (!names.add(name)) throw new IllegalArgumentException(where + ": the room " + name + " is named twice");
        if (!Gdx.files.internal(path).exists()) throw new IllegalArgumentException(where + ": there is no map " + path);
        TiledMapData map = TiledMapData.load(path, assets);
        for (TiledObject marker : map.layer(RoomLayout.MARKERS))
            if ((RoomLayout.ROOM.equals(marker.type) || RoomLayout.SIDE_ROOM.equals(marker.type)) && !name.equals(marker.name))
                throw new IllegalArgumentException(where + ": " + path + " holds the " + marker.type + " " + marker.name + ", not " + name);
        Set<Integer> ids = new HashSet<>();
        for (List<TiledObject> layer : map.objectGroups.values()) for (TiledObject o : layer)
            if (!ids.add(o.id)) throw new IllegalArgumentException(where + ": " + path + " uses the object id " + o.id + " twice");
        ParallaxRenderer.refuseACaveWithoutRock(map);
        return map;
    }
}
