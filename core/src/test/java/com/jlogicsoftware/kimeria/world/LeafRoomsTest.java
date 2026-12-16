package com.jlogicsoftware.kimeria.world;

import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import java.io.IOException;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** The {@code leaves} property of a {@code Room} marker (#473): parsed per room, default 0, and the leaves follow the room. */
class LeafRoomsTest {
    private static final float STEP = 1f / 60f;
    private static final int LEAVES = 100, MOB_ROOM = 0, DEADFALL_ROOM = 1, ESCALATORS_ROOM = 2, TRAPS_ROOM = 3;
    private final HeadlessLevelHarness harness = new HeadlessLevelHarness();

    @BeforeEach void setUp() { harness.setUp(); harness.visualEffects(true); }
    @AfterEach void tearDown() { harness.restoreGlobals(); }

    private Player player() { return new Player(harness.assets(), harness.game(), 0, 0); }

    @Test void everyRoomOfForest0AndForest1AuthorsLeaves() {
        for (String map : new String[] {"forest-0", "forest-1"}) {
            Level level = harness.roomOf(map, 0);
            for (int i = 0; i < level.roomLayout.rooms.size(); i++) {
                String id = level.roomLayout.rooms.get(i).id();
                // A cave side room (D209) has no tree or crown, so no leaves fall in it.
                assertEquals(id.endsWith("-cave") ? 0 : LEAVES, level.roomLayout.rooms.get(i).leaves(), map + " room " + id);
            }
        }
        assertEquals("forest-1-escalators", harness.roomOf("forest-1", ESCALATORS_ROOM).roomLayout.rooms.get(ESCALATORS_ROOM).id());
        assertEquals("forest-1-traps", harness.roomOf("forest-1", TRAPS_ROOM).roomLayout.rooms.get(TRAPS_ROOM).id());
    }

    @Test void aRoomStartsWithItsLeaves() {
        assertEquals(LEAVES, harness.roomOf("forest-1", MOB_ROOM).leafFx().particles().count());
        assertEquals(LEAVES, harness.roomOf("forest-1", DEADFALL_ROOM).leafFx().particles().count());
    }

    @Test void leavesRestartWhenTheRoomChangesInsteadOfAddingToThem() {
        Level level = harness.roomOf("forest-1", DEADFALL_ROOM);
        for (int f = 0; f < 120; f++) level.update(STEP);
        assertTrue(level.leafFx().particles().count() > 0);
        level.enterNextRoom(player());
        assertEquals(LEAVES, level.leafFx().particles().count(), "the next room's own set, not the old one plus new");
    }

    @Test void deathAndRetryRestartTheLeavesInsteadOfAddingToThem() {
        Level level = harness.roomOf("forest-1", DEADFALL_ROOM);
        for (int f = 0; f < 600; f++) level.update(STEP);
        level.resetCurrentRoom(player());
        assertEquals(LEAVES, level.leafFx().particles().count(), "a fresh set, not the old one plus new");
        level.fx.environment.clear();
        assertEquals(LEAVES, level.leafFx().particles().count(), "the screen-effect clear (death, camera) is not the room's");
    }

    /** A trap added to the catalogue (docs/TRAPS.md) without a place in {@code Level.LEAF_AVOIDED} would let leaves start over its column. */
    @Test void everyTrapOfTheCatalogueKeepsLeavesOffItsColumn() throws IOException {
        Set<String> missing = new HashSet<>(TrapCatalogTest.table(TrapCatalogTest.read(TrapCatalogTest.TRAPS), "trap-catalogue").keySet());
        missing.removeAll(Level.LEAF_AVOIDED);
        // A Rooms-layer marker is never an object of the SpawnPoints layer that the leaves read; the decoy portal is harmless and its ledge
        // is kept clear of crowns by D162's own gate (#855).
        missing.removeAll(TrapCatalogTest.ROOMS_LAYER_TYPES);
        assertTrue(missing.isEmpty(), "trap types missing from Level.LEAF_AVOIDED: " + missing);
    }
}
