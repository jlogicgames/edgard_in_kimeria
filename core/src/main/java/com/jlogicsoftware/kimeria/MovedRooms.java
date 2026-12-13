package com.jlogicsoftware.kimeria;

import com.jlogicsoftware.kimeria.entity.items.ItemType;

import java.util.List;
import java.util.Set;

/**
 * The rooms that moved from one level to the next since a save was written (D243): the rooms that left forest-2 for forest-3, and the boss room
 * that left forest-3 for forest-4 with the healer and the two ingredients. A save written before a split names a moved room in the old level, and
 * Continue must open it in the new one with what the run held. No level of today has a room of these names or an ingredient of these ids in the old
 * place, so such a save is told by its names alone, and one of today never matches. The moves are applied in order, so a save from before both
 * reaches the last home. Read only: the next room entered writes the save anew.
 */
final class MovedRooms {
    /** The first move, whose side-trip marks {@link SavedProgress} also reads. */
    static final String FROM = "forest-2", TO = "forest-3";
    /** The Bat (out of forest-walls, which stayed) and the Mushroom: their map object ids, which live in forest-4 now (the roots hold one, the gorge the other). */
    private static final Set<Integer> INGREDIENTS = Set.of(94, 95);
    /** The level the ingredients are found in now. */
    private static final String INGREDIENTS_HOME = "forest-4";
    /** What the healer took for the elixir when the save was written ({@code coinPrice}, D227). */
    private static final int PAID = 6;

    /** One level's rooms leaving it: the rooms and side rooms that moved, and the coins of the map objects that lie in the new level again. */
    private record Move(String from, String to, Set<String> rooms, Set<String> sideRooms, Set<Integer> coins) { }

    private static final List<Move> MOVES = List.of(
        new Move(FROM, TO, Set.of("forest-glade", "forest-ridge", "forest-copse", "forest-fork", "forest-boss"), Set.of("forest-copse-den", "forest-fork-den"),
            Set.of(37, 39, 57, 63, 87)), // three in forest-copse-den, two in forest-fork-den
        new Move("forest-3", "forest-4", Set.of("forest-boss"), Set.of(), Set.of())); // forest-4 holds no coin of its own

    private MovedRooms() { }

    /** The level index a save of {@code index} continues at, from its room ({@code null} when it names none) and its side-trip mark. */
    static int level(int index, RoomSave room, String sideTrip) {
        int result = index;
        RoomSave at = room;
        for (Move move : MOVES) {
            int from = KimeriaGame.levelNames().indexOf(move.from()), to = KimeriaGame.levelNames().indexOf(move.to());
            boolean moved = at != null && move.from().equals(at.level()) && move.rooms().contains(at.room());
            if (result == from && (moved || move.sideRooms().contains(sideTrip))) result = to;
            at = apply(move, at);
        }
        return result;
    }

    /**
     * The room save as today's maps have it: an ingredient that moved counts as found in its new level, whichever of the levels the run is
     * in, and a moved room is a room of the level it moved to. The level's start, which Restart Level goes back to, then holds every coin the
     * run has but those of the side rooms that lie in the new level again; the fireballs stay those the old level began with.
     */
    static RoomSave room(RoomSave save) {
        RoomSave result = save;
        for (Move move : MOVES) result = apply(move, result);
        return result;
    }

    private static RoomSave apply(Move move, RoomSave save) {
        if (save == null) return null;
        List<ArtifactInventory.Pickup> pickups = save.pickups().stream().map(MovedRooms::homed).toList();
        if (!move.from().equals(save.level())) return pickups.equals(save.pickups()) ? save : with(save, save.level(), save.levelCoins(), pickups);
        boolean moved = move.rooms().contains(save.room());
        int levelCoins = save.levelCoins();
        if (moved) {
            int taken = (int) save.taken().stream().filter(move.coins()::contains).count();
            levelCoins = Math.max(levelCoins, save.coins() + (save.elixir() ? PAID : 0) - taken);
        }
        return with(save, moved ? move.to() : move.from(), levelCoins, pickups);
    }

    private static ArtifactInventory.Pickup homed(ArtifactInventory.Pickup p) {
        boolean old = ("forest-2".equals(p.level()) || "forest-3".equals(p.level())) && INGREDIENTS.contains(p.objectId()) && (p.type() == ItemType.BAT || p.type() == ItemType.MUSHROOM);
        return old ? new ArtifactInventory.Pickup(INGREDIENTS_HOME, p.objectId(), p.type(), p.page()) : p;
    }

    private static RoomSave with(RoomSave save, String level, int levelCoins, List<ArtifactInventory.Pickup> pickups) {
        return new RoomSave(level, save.room(), levelCoins, save.coins(), save.levelAmmo(), save.ammo(), save.healerMet(), save.elixir(), save.taken(), save.defeated(), pickups, save.earlier());
    }
}
