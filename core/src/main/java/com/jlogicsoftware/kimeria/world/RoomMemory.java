package com.jlogicsoftware.kimeria.world;

import com.jlogicsoftware.kimeria.RoomObject;
import com.jlogicsoftware.kimeria.RoomSave;
import com.jlogicsoftware.kimeria.entity.Restorable;
import com.jlogicsoftware.kimeria.entity.enemy.Enemy;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.tiled.TiledObject;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * What a level remembers of its rooms while it is played (#977): the pickups, the dead, every room as it was left, and the side trip (D205).
 *
 * <p>What lives for one visit is keyed by the bare object id: {@link #enemies} and {@link #owners} hold the room being played and nothing else, and a
 * {@link Visit} is only ever read under its room's index, so a room's name in every key would repeat what the map says already. What outlives the visit, the
 * pickups and what a save names, is a {@link RoomObject}. Room change only, but for {@link #at}: it allocates.
 */
final class RoomMemory {
    /** A room as it was left: its monsters, its dead and the state of each {@link Restorable}, by object id. */
    private record Visit(Map<Integer, Enemy<?>> enemies, Set<Integer> defeated, Map<Integer, Object> states) {
        /** The room is as authored but for its dead. */
        static Visit ofTheDead(Set<Integer> defeated) { return new Visit(Map.of(), defeated, Map.of()); }
    }

    /** The long room as the hero left it for its side room, and the pickups he had not secured there. */
    private record Trip(Visit visit, Set<RoomObject> pending) { }

    private final List<RoomMap> rooms;
    /** The room being played, by its index. */
    int room;
    /** The hero enters the room, where a death or a retry builds it again. */
    private boolean revisiting;
    /** The last secured visit of each room, by its index. */
    final Map<Integer, Visit> visits = new HashMap<>();
    /** The monsters of the room being played. */
    final Map<Integer, Enemy<?>> enemies = new HashMap<>();
    /** Its objects with a state to restore, those too that have left the level's lists. */
    final Map<Integer, Restorable<?>> owners = new HashMap<>();
    /** What was picked up in this room and is lost with a death, and what is secured. */
    final Set<RoomObject> pending = new HashSet<>(), kept = new HashSet<>();
    /**
     * The side trip (D205), null outside one. It is kept apart from the long room's secured visit, so that a death there afterwards still resets the room as D3 says;
     * {@link #tripDefeated}, the dead of the trip's snapshot, stay dead while the room is still the same visit.
     */
    private Trip trip;
    private final Set<Integer> tripDefeated = new HashSet<>();
    /** The long room is being rebuilt as the hero left it: what he had not secured there is kept, not rolled back. */
    boolean comingBack;

    RoomMemory(List<RoomMap> rooms) { this.rooms = rooms; }

    /** The room starts: nothing of the one before is live, and what was not secured is gone. */
    void enter(int room, boolean revisit) {
        this.room = room;
        revisiting = revisit;
        enemies.clear();
        owners.clear();
        if (comingBack) return;
        tripDefeated.clear();
        pending.clear();
    }

    /** An object of the current room, as the run remembers it (D286). */
    RoomObject at(int id) { return new RoomObject(rooms.get(room).room.id(), id); }

    /** The pickup is the hero's already: secured, or still provisional in a long room rebuilt from a side trip's snapshot. */
    boolean taken(int id) { return kept.contains(at(id)) || comingBack && pending.contains(at(id)); }

    void keepPickups() {
        kept.addAll(pending);
        pending.clear();
    }

    // ---- the rooms as they were left ----

    void secure(Player hero) { visits.put(room, snapshot(hero)); }

    /** What the hero carries belongs to the room: he puts it down first. */
    private Visit snapshot(Player hero) {
        hero.releaseCarriedForRoomSecure();
        Set<Integer> defeated = new HashSet<>(tripDefeated);
        if (visits.get(room) != null) defeated.addAll(visits.get(room).defeated);
        enemies.forEach((id, enemy) -> { if (enemy.isDefeated()) defeated.add(id); });
        Map<Integer, Object> states = new HashMap<>();
        owners.forEach((id, owner) -> states.put(id, owner.snapshot()));
        return new Visit(Map.copyOf(enemies), defeated, states);
    }

    private Visit saved() { return comingBack ? trip.visit : visits.get(room); }

    /** The monster of a room entered before is not made again: it is dead, or it is back in {@code ground} as it was left. */
    boolean retains(int id, RoomGround ground, Player hero) {
        Visit saved = saved();
        if (saved == null) return false;
        if (saved.defeated.contains(id)) return true;
        Enemy<?> enemy = saved.enemies.get(id);
        if (!revisiting || enemy == null) return false;
        enemy.revisit(hero);
        enemies.put(id, enemy);
        ground.objects.add(enemy);
        return true;
    }

    /** Puts every {@link Restorable} of the rebuilt room into the state it was left in; one that was gone by then leaves the level's lists again. */
    void restoreObjects(RoomGround ground) {
        Visit saved = saved();
        if (saved == null) return;
        saved.states.forEach((id, state) -> restore(owners.get(id), state));
        for (Restorable<?> owner : owners.values()) {
            if (!owner.isRemoved()) continue;
            ground.objects.remove(owner);
            ground.escalators.remove(owner);
            ground.fallingPlatforms.remove(owner);
            ground.collisionBlocks.remove(owner);
        }
    }

    /** The state was taken from the object of the same id in the same room, so of the same type. */
    @SuppressWarnings("unchecked")
    private static <S> void restore(Restorable<S> owner, Object state) { owner.restore((S) state); }

    /** Every room is as authored again but for its dead and what was picked up there (D183). */
    void forgetAllButTheDead() { visits.replaceAll((room, visit) -> Visit.ofTheDead(visit.defeated)); }

    // ---- the side trip ----

    void startTrip(Player hero) { trip = new Trip(snapshot(hero), Set.copyOf(pending)); }

    /** From here to {@link #endTrip} the long room is rebuilt as the hero left it. */
    void comeBack() {
        pending.addAll(trip.pending);
        comingBack = true;
    }

    void endTrip() {
        comingBack = false;
        tripDefeated.addAll(trip.visit.defeated);
        trip = null;
    }

    // ---- the save ----

    /** The killed monsters of the rooms left behind. */
    Set<RoomObject> defeated() {
        Set<RoomObject> out = new HashSet<>();
        visits.forEach((room, visit) -> { for (int id : visit.defeated) out.add(new RoomObject(rooms.get(room).room.id(), id)); });
        return out;
    }

    /** Continue (D226): the pickups and the dead of every room as the save names them, the rooms otherwise as authored. */
    void restore(RoomSave save) {
        for (int r = 0; r < rooms.size(); r++) {
            Set<Integer> dead = new HashSet<>();
            for (TiledObject o : rooms.get(r).layer(RoomMap.SPAWN_POINTS)) {
                RoomObject at = new RoomObject(rooms.get(r).room.id(), o.id);
                if (save.taken().contains(at)) kept.add(at);
                if (save.defeated().contains(at)) dead.add(o.id);
            }
            if (!dead.isEmpty()) visits.put(r, Visit.ofTheDead(dead));
        }
    }
}
