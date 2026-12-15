package com.jlogicsoftware.kimeria.testsupport;

import com.badlogic.gdx.Gdx;
import com.jlogicsoftware.kimeria.tiled.TiledObject;
import com.jlogicsoftware.kimeria.world.LevelPlan;
import com.jlogicsoftware.kimeria.world.RoomLayout;
import com.jlogicsoftware.kimeria.world.RoomMap;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A shipped level as a whole, whatever files hold it (#977): one long map, or a list of rooms with a map each. For a check that counts or looks for
 * something in the level; a check of one room reads {@link LevelPlan#rooms}. {@code Gdx.files} must be set.
 */
public final class LevelMaps {
    private static final Pattern LISTED = Pattern.compile("(?m)^room (\\S+)"), DECOY = Pattern.compile("<object [^>]*name=\"([^\"]+)\" type=\"DecoyPortal\"");

    private LevelMaps() { }

    /** The objects of a layer in every room, the caves last. Their x is the x of their own map. */
    public static List<TiledObject> objects(LevelPlan plan, String layer) {
        List<TiledObject> all = new ArrayList<>();
        for (RoomMap room : plan.rooms) all.addAll(room.layer(layer));
        return all;
    }

    /** The rooms' indices in play order, the caves after them in the order of the rooms their portals stand in: one order for a long map and a list. */
    public static List<Integer> order(RoomLayout layout) {
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < layout.linearCount; i++) order.add(i);
        for (int i = 0; i < layout.linearCount; i++)
            for (int cave = layout.linearCount; cave < layout.rooms.size(); cave++) if (layout.decoyTo(cave).longRoom() == i) order.add(cave);
        return order;
    }

    /** The text of every map file of the level, its rooms and their caves; the backdrop the levels share is not in it. */
    public static String text(String level) {
        var longMap = Gdx.files.internal("tiles/" + level + ".tmx");
        if (longMap.exists()) return longMap.readString("UTF-8");
        String folder = "tiles/" + level.substring(0, level.lastIndexOf('-')) + "/";
        StringBuilder all = new StringBuilder();
        Matcher rooms = LISTED.matcher(Gdx.files.internal("tiles/" + level + ".level").readString("UTF-8"));
        while (rooms.find()) {
            String room = Gdx.files.internal(folder + rooms.group(1) + ".tmx").readString("UTF-8");
            all.append(room);
            Matcher caves = DECOY.matcher(room);
            while (caves.find()) all.append(Gdx.files.internal(folder + caves.group(1) + ".tmx").readString("UTF-8"));
        }
        return all.toString();
    }
}
