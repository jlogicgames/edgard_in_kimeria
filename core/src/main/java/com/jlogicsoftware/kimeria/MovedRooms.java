package com.jlogicsoftware.kimeria;

import com.jlogicsoftware.kimeria.entity.items.ItemType;

import java.util.HashSet;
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
            at = apply(move, at, room == null ? null : room.level());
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
        String origin = save == null ? null : save.level();
        for (Move move : MOVES) result = apply(move, result, origin);
        return result;
    }

    private static RoomSave apply(Move move, RoomSave save, String origin) {
        if (save == null) return null;
        List<ArtifactInventory.Pickup> pickups = save.pickups().stream().map(MovedRooms::homed).toList();
        Set<Integer> taken = takenWithoutIngredients(save);
        if (!move.from().equals(save.level())) return pickups.equals(save.pickups()) && taken.equals(save.taken()) ? save : with(save, save.level(), save.levelCoins(), taken, pickups, save.earlier());
        boolean moved = move.rooms().contains(save.room());
        int levelCoins = save.levelCoins();
        Set<String> earlier = save.earlier();
        if (moved) {
            int took = (int) taken.stream().filter(move.coins()::contains).count();
            levelCoins = Math.max(levelCoins, save.coins() + (save.elixir() ? PAID : 0) - took);
            if (!earlier.contains(move.from() + ":" + RoomSave.RECORDED)) earlier = merged(earlier, recordOfLeft(move, taken, origin));
        }
        return with(save, moved ? move.to() : move.from(), levelCoins, taken, pickups, earlier);
    }

    private static Set<String> merged(Set<String> a, Set<String> b) {
        Set<String> out = new HashSet<>(a);
        out.addAll(b);
        return out;
    }

    /**
     * What the run remembers of the level a move left (#959), for a save from before the record: the level was recorded, and its coins taken
     * are the save's {@code taken} less what is not that level's. Without it the healer's way back could not lead into the level and would
     * send the hero round forest-4, which holds no coin, for ever. forest-2's record leaves out the ids of the coins that moved to forest-3 (they
     * are forest-3's now); forest-3's, for a save that began in forest-2, holds only those. Levels before these (forest-0, forest-1) were never
     * written down by the old build: which of their coins were taken is not known, so they stay unrecorded and the way back skips them.
     */
    private static Set<String> recordOfLeft(Move move, Set<Integer> taken, String origin) {
        Set<String> out = new HashSet<>();
        out.add(move.from() + ":" + RoomSave.RECORDED);
        boolean first = move == MOVES.get(0);
        for (int id : taken) {
            boolean ours = first ? !move.coins().contains(id) : !FROM.equals(origin) || MOVES.get(0).coins().contains(id);
            if (ours) out.add(move.from() + ":" + id);
        }
        return out;
    }

    /**
     * The ids of the old ingredients (94, 95) in {@code taken} are not coins: today's forest-3 den holds a coin with id 95, and a save that took the
     * Mushroom from the old den (told by the ingredient it holds, or by the elixir it paid) must not hide it. A save of today never matches.
     */
    private static Set<Integer> takenWithoutIngredients(RoomSave save) {
        if (!"forest-2".equals(save.level()) && !"forest-3".equals(save.level())) return save.taken();
        Set<Integer> out = new HashSet<>(save.taken());
        for (ArtifactInventory.Pickup p : save.pickups()) if (homed(p) != p) out.remove(p.objectId());
        if (save.elixir()) out.removeAll(INGREDIENTS);
        return out.equals(save.taken()) ? save.taken() : out;
    }

    private static ArtifactInventory.Pickup homed(ArtifactInventory.Pickup p) {
        boolean old = ("forest-2".equals(p.level()) || "forest-3".equals(p.level())) && INGREDIENTS.contains(p.objectId()) && (p.type() == ItemType.BAT || p.type() == ItemType.MUSHROOM);
        return old ? new ArtifactInventory.Pickup(INGREDIENTS_HOME, p.objectId(), p.type(), p.page()) : p;
    }

    private static RoomSave with(RoomSave save, String level, int levelCoins, Set<Integer> taken, List<ArtifactInventory.Pickup> pickups, Set<String> earlier) {
        return new RoomSave(level, save.room(), levelCoins, save.coins(), save.levelAmmo(), save.ammo(), save.healerMet(), save.elixir(), taken, save.defeated(), pickups, earlier);
    }
}
