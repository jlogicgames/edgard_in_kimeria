package com.jlogicsoftware.kimeria;

import java.util.List;
import java.util.Set;

/**
 * The rooms that left forest-2 for forest-3 (D243): a save written before the split names them in forest-2, and Continue must open them in
 * forest-3 with what the run held. No forest-2 of today has a room of these names or an object of these ids, so such a save is told by
 * its names alone, and one of today never matches. Read only: the next room entered writes the save anew.
 */
final class MovedRooms {
    static final String FROM = "forest-2", TO = "forest-3";
    private static final Set<String> ROOMS = Set.of("forest-glade", "forest-ridge", "forest-copse", "forest-fork", "forest-boss");
    private static final Set<String> SIDE_ROOMS = Set.of("forest-copse-den", "forest-fork-den");
    /** The map object ids of the ingredients that moved: the Bat (out of forest-walls, which stayed) and the Mushroom. */
    private static final Set<Integer> INGREDIENTS = Set.of(94, 95);
    /** The coins of the side rooms that moved: three in forest-copse-den, two in forest-fork-den. */
    private static final Set<Integer> COINS = Set.of(37, 39, 57, 63, 87);
    /** What the healer took for the elixir when the save was written ({@code coinPrice}, D227). */
    private static final int PAID = 6;

    private MovedRooms() { }

    /** The level index a save of {@code index} continues at, from its room ({@code null} when it names none) and its side-trip mark. */
    static int level(int index, RoomSave room, String sideTrip) {
        int from = KimeriaGame.levelNames().indexOf(FROM), to = KimeriaGame.levelNames().indexOf(TO);
        boolean moved = room != null && FROM.equals(room.level()) && ROOMS.contains(room.room());
        return index == from && (moved || SIDE_ROOMS.contains(sideTrip)) ? to : index;
    }

    /**
     * The room save as today's maps have it: an ingredient that moved counts as found in forest-3, whichever of the two levels the run is
     * in, and a moved room is a room of forest-3. The level's start, which Restart Level goes back to, then holds every coin the run has but
     * those of the side rooms, which lie in forest-3 again; the fireballs stay those forest-2 began with.
     */
    static RoomSave room(RoomSave save) {
        if (save == null || !FROM.equals(save.level())) return save;
        List<ArtifactInventory.Pickup> pickups = save.pickups().stream()
            .map(p -> FROM.equals(p.level()) && INGREDIENTS.contains(p.objectId()) ? new ArtifactInventory.Pickup(TO, p.objectId(), p.type(), p.page()) : p).toList();
        boolean moved = ROOMS.contains(save.room());
        int levelCoins = save.levelCoins();
        if (moved) {
            int taken = (int) save.taken().stream().filter(COINS::contains).count();
            levelCoins = Math.max(levelCoins, save.coins() + (save.elixir() ? PAID : 0) - taken);
        }
        return new RoomSave(moved ? TO : FROM, save.room(), levelCoins, save.coins(), save.levelAmmo(), save.ammo(), save.healerMet(), save.elixir(),
            save.taken(), save.defeated(), pickups);
    }
}
