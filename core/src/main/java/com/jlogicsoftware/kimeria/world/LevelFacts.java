package com.jlogicsoftware.kimeria.world;

import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.entity.items.ItemType;
import com.jlogicsoftware.kimeria.tiled.TiledMapData;
import com.jlogicsoftware.kimeria.tiled.TiledObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Set;

/**
 * What a level holds and what its healer asks, counted once from its rooms as authored (#977): the coins, the lore pages, the recipe, the price and the
 * boss's room. What the run has taken of it is the {@link Level}'s. A pickup in a cave counts for the room that holds the cave's portal.
 */
public final class LevelFacts {
    private record Pickup(int id, ItemType type, int room) { }

    private final List<Pickup> pickups = new ArrayList<>();
    /** The main route's rooms, in play order. */
    private final List<String> route = new ArrayList<>();
    /** The ids of the coins and of the lore pages (D274), the caves' among them. */
    public final Set<Integer> coins, pages;
    /** The artifacts of the healer's recipe, the map's {@code ingredients}, e.g. "BAT,MUSHROOM"; a mistyped name fails the load. */
    public final Set<ItemType> ingredients;
    /** What the healer asks in coins, the map's {@code coinPrice} (D227); 0 in a level that sells no elixir. */
    public final int coinPrice;
    public final boolean healerBeforeBoss;
    /** The index of the boss's room, or -1. */
    public final int bossRoom;

    LevelFacts(TiledMapData map, List<RoomMap> rooms) {
        int boss = -1;
        for (int i = 0; i < rooms.size(); i++) {
            RoomMap room = rooms.get(i);
            if (!room.room.side()) route.add(room.room.id());
            for (TiledObject o : room.layer(RoomMap.SPAWN_POINTS)) {
                if ("Boss".equals(o.type) && boss < 0) boss = i;
                if ("Collectable".equals(o.type))
                    pickups.add(new Pickup(o.id, ItemType.fromMapName(o.name), room.decoyTo == null ? i : room.decoyTo.longRoom()));
            }
        }
        bossRoom = boss;
        coins = ids(ItemType.COIN);
        pages = ids(ItemType.PAGE);
        Set<ItemType> recipe = EnumSet.noneOf(ItemType.class);
        for (String token : map.prop("ingredients", "").split(",")) if (!token.isBlank()) recipe.add(ItemType.fromMapName(token.trim()));
        ingredients = Collections.unmodifiableSet(recipe);
        coinPrice = map.propInt("coinPrice", 0);
        healerBeforeBoss = map.propBool("healerBeforeBoss", false);
    }

    /** The facts of a level that is not being played; reads its map and drops it. */
    public static LevelFacts load(Assets assets, String levelName) {
        TiledMapData map = TiledMapData.load("tiles/" + levelName + ".tmx", assets);
        return new LevelFacts(map, RoomMap.of(map, new RoomLayout(map)));
    }

    private Set<Integer> ids(ItemType type) {
        Set<Integer> ids = new HashSet<>();
        for (Pickup p : pickups) if (p.type == type) ids.add(p.id);
        return Collections.unmodifiableSet(ids);
    }

    /** The room before the boss's, where the healer waits at its exit; 0 in a level with none. */
    public int healerRoom() { return Math.max(0, bossRoom - 1); }

    /** The name of {@link #healerRoom}; "" if no healer waits there. */
    public String healerRoomName() { return healerBeforeBoss && bossRoom > 0 ? route.get(bossRoom - 1) : ""; }

    /**
     * The last room of the route from which, going on to the end of the level, every type in {@code lacking} and {@code coinsWanted} coins still lie untaken
     * (#959); -1 when there is none.
     */
    int lastRoomWith(Set<ItemType> lacking, int coinsWanted, Set<Integer> taken) {
        Set<ItemType> found = EnumSet.noneOf(ItemType.class);
        int coinsFound = 0;
        for (int room = route.size() - 1; room >= 0; room--) {
            for (Pickup p : pickups) {
                if (p.room != room || taken.contains(p.id)) continue;
                if (p.type == ItemType.COIN) coinsFound++; else if (lacking.contains(p.type)) found.add(p.type);
            }
            if (found.containsAll(lacking) && coinsFound >= coinsWanted) return room;
        }
        return -1;
    }

    /** How many coins not in {@code taken} each room of the route holds, in play order, for the way back across levels (#959). */
    public LinkedHashMap<String, Integer> untakenCoinRooms(Set<Integer> taken) {
        LinkedHashMap<String, Integer> rooms = new LinkedHashMap<>();
        for (String room : route) rooms.put(room, 0);
        for (Pickup p : pickups) if (p.type == ItemType.COIN && !taken.contains(p.id)) rooms.merge(route.get(p.room), 1, Integer::sum);
        return rooms;
    }
}
