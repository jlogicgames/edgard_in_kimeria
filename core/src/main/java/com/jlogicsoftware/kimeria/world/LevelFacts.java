package com.jlogicsoftware.kimeria.world;

import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.RoomObject;
import com.jlogicsoftware.kimeria.entity.items.ItemType;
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
    /** What a level may set, in its list. */
    static final String HEALER = "healerBeforeBoss", INGREDIENTS = "ingredients", COIN_PRICE = "coinPrice", FIREBALL_PRICE = "fireballPrice";

    private record Pickup(RoomObject at, ItemType type, int room) { }

    private final List<Pickup> pickups = new ArrayList<>();
    /** The main route's rooms, in play order. */
    private final List<String> route = new ArrayList<>();
    /** The coins and the lore pages (D274), the caves' among them. */
    public final Set<RoomObject> coins, pages;
    /** The artifacts of the healer's recipe, the level's {@code ingredients}, e.g. "BAT,MUSHROOM"; a mistyped name fails the load. */
    public final Set<ItemType> ingredients;
    /** What the healer asks in coins, the level's {@code coinPrice} (D227); 0 in a level that sells no elixir. */
    public final int coinPrice;
    /** What the healer asks for his fireballs, the level's {@code fireballPrice} (D304); 0 in a level that sells none. */
    public final int fireballPrice;
    public final boolean healerBeforeBoss;
    /** The index of the boss's room, or -1. */
    public final int bossRoom;

    LevelFacts(LevelPlan plan) {
        List<RoomMap> rooms = plan.rooms;
        int boss = -1;
        for (int i = 0; i < rooms.size(); i++) {
            RoomMap room = rooms.get(i);
            if (!room.room.side()) route.add(room.room.id());
            for (TiledObject o : room.layer(RoomMap.SPAWN_POINTS)) {
                if ("Boss".equals(o.type) && boss < 0) boss = i;
                if ("Collectable".equals(o.type))
                    pickups.add(new Pickup(new RoomObject(room.room.id(), o.id), ItemType.fromMapName(o.name), room.decoyTo == null ? i : room.decoyTo.longRoom()));
            }
        }
        bossRoom = boss;
        coins = all(ItemType.COIN);
        pages = all(ItemType.PAGE);
        ingredients = Collections.unmodifiableSet(recipe(plan.properties.getOrDefault(INGREDIENTS, "")));
        coinPrice = price(COIN_PRICE, plan.properties.getOrDefault(COIN_PRICE, "0"));
        fireballPrice = price(FIREBALL_PRICE, plan.properties.getOrDefault(FIREBALL_PRICE, "0"));
        healerBeforeBoss = yes(plan.properties.getOrDefault(HEALER, "false"));
    }

    /** Refuses a value the level property {@code name} cannot have, so that {@link LevelPlan} can say where it stands. */
    static void check(String name, String value) {
        switch (name) {
            case INGREDIENTS -> recipe(value);
            case COIN_PRICE, FIREBALL_PRICE -> price(name, value);
            case HEALER -> yes(value);
            default -> throw new IllegalArgumentException("a level has no property " + name);
        }
    }

    private static Set<ItemType> recipe(String value) {
        Set<ItemType> recipe = EnumSet.noneOf(ItemType.class);
        for (String token : value.split(",")) if (!token.isBlank()) recipe.add(ItemType.fromMapName(token.trim()));
        return recipe;
    }

    private static int price(String name, String value) {
        int price;
        try {
            price = Integer.parseInt(value);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(name + " is a number of coins, not '" + value + "'", e);
        }
        if (price < 0) throw new IllegalArgumentException(name + " is a number of coins, not '" + value + "'");
        return price;
    }

    /** {@code true} or {@code false} and nothing else: {@code Boolean.parseBoolean} reads a mistyped {@code true} as false. */
    private static boolean yes(String value) {
        if (!"true".equals(value) && !"false".equals(value)) throw new IllegalArgumentException(HEALER + " is true or false, not '" + value + "'");
        return "true".equals(value);
    }

    /** The facts of a level that is not being played; reads its maps and drops them. */
    public static LevelFacts load(Assets assets, String levelName) { return new LevelFacts(LevelPlan.load(assets, levelName)); }

    private Set<RoomObject> all(ItemType type) {
        Set<RoomObject> all = new HashSet<>();
        for (Pickup p : pickups) if (p.type == type) all.add(p.at);
        return Collections.unmodifiableSet(all);
    }

    /** The room before the boss's, where the healer waits at its exit; 0 in a level with none. */
    public int healerRoom() { return Math.max(0, bossRoom - 1); }

    /** The name of {@link #healerRoom}; "" if no healer waits there. */
    public String healerRoomName() { return healerBeforeBoss && bossRoom > 0 ? route.get(bossRoom - 1) : ""; }

    /**
     * The last room of the route from which, going on to the end of the level, every type in {@code lacking} and {@code coinsWanted} coins still lie untaken
     * (#959); -1 when there is none.
     */
    int lastRoomWith(Set<ItemType> lacking, int coinsWanted, Set<RoomObject> taken) {
        Set<ItemType> found = EnumSet.noneOf(ItemType.class);
        int coinsFound = 0;
        for (int room = route.size() - 1; room >= 0; room--) {
            for (Pickup p : pickups) {
                if (p.room != room || taken.contains(p.at)) continue;
                if (p.type == ItemType.COIN) coinsFound++; else if (lacking.contains(p.type)) found.add(p.type);
            }
            if (found.containsAll(lacking) && coinsFound >= coinsWanted) return room;
        }
        return -1;
    }

    /** How many coins not in {@code taken} each room of the route holds, in play order, for the way back across levels (#959). */
    public LinkedHashMap<String, Integer> untakenCoinRooms(Set<RoomObject> taken) {
        LinkedHashMap<String, Integer> rooms = new LinkedHashMap<>();
        for (String room : route) rooms.put(room, 0);
        for (Pickup p : pickups) if (p.type == ItemType.COIN && !taken.contains(p.at)) rooms.merge(route.get(p.room), 1, Integer::sum);
        return rooms;
    }
}
