package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.entity.items.Collectable;
import com.jlogicsoftware.kimeria.entity.items.ItemType;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The level-end count of what was found (D274, #980) on the real shipped maps: what each level holds, what a walk through its rooms finds, and
 * that the caves (side rooms of the same map, D209) are counted with their level. The totals are read off the maps: forest-1 holds 1 page and 3
 * coins (the tree room's and one in each of its two caves, D305), forest-2 2 pages (the fissure's, and the burrow cave's) and 3 coins (the canopy's and one in each of
 * the verge and weir dens), forest-0 none, forest-3 2 coins in its two dens and no page. The room save's round trip and the healer's payment are checked on the real game in {@code KimeriaGameRoomSaveTest}.
 */
class LevelFindsTest {
    private final HeadlessLevelHarness h = new HeadlessLevelHarness();

    @BeforeEach void setUp() { h.setUp(); }
    @AfterEach void tearDown() { h.restoreGlobals(); }

    private Player fresh() { return new Player(h.assets(), h.game(), 0, 0); }

    private static void stand(Level level, Rectangle r) {
        level.player.position.set(r.x + r.width / 2 - Player.BODY_OFFSET_X - Player.BODY_WIDTH / 2f, r.y + r.height / 2 - Player.BODY_OFFSET_Y - Player.BODY_HEIGHT / 2f);
    }

    /** Takes every pickup of {@code type} in the room the hero is in, as walking into it does. */
    private int take(Level level, ItemType type) {
        List<Collectable> here = level.objects.stream().filter(Collectable.class::isInstance).map(Collectable.class::cast).filter(c -> c.type() == type).toList();
        for (Collectable c : here) c.collideWithPlayer();
        return here.size();
    }

    private void takeBoth(Level level) { take(level, ItemType.COIN); take(level, ItemType.PAGE); }

    /** The side room of the decoy in the room the hero is in: in, everything taken, and out by its exit portal (D205). */
    private void visitSideRoom(Level level) {
        RoomLayout.Decoy decoy = level.roomLayout.decoyIn(level.currentRoomNumber() - 1);
        if (decoy == null) return;
        stand(level, decoy.rect());
        level.beginLeaving();
        level.enterNextRoom(fresh());
        assertTrue(level.inSideRoom());
        takeBoth(level);
        stand(level, level.roomLayout.rooms.get(decoy.sideRoom()).exit());
        level.beginLeaving();
        level.enterNextRoom(fresh());
        assertFalse(level.inSideRoom());
    }

    /** Through every room of the level taking what lies there (the side rooms too when asked), then the last exit: what the salute counts. */
    private void walkAndTake(Level level, boolean sideRooms) {
        for (;;) {
            takeBoth(level);
            if (sideRooms) visitSideRoom(level);
            if (!level.hasNextRoom()) break;
            level.enterNextRoom(fresh());
        }
        level.keepPickups();
    }

    private Level level(String map) { return h.roomOf(map, 0); }

    @Test void theTutorialHoldsNothingAndTheBossLevelOnlyItsCaves() {
        LevelFinds tutorial = level("forest-0").finds();
        assertEquals(new LevelFinds(0, 0, 0, 0), tutorial);
        assertFalse(tutorial.any(), "forest-0 has nothing to count, so the salute shows nothing");
        LevelFinds boss = level("forest-4").finds();
        assertEquals(new LevelFinds(0, 3, 0, 3), boss, "forest-4 holds pages 5 and 6 in its roots and pale caves, page 8 in the midges den (#995) and three coins in the noose, logs and scar dens (#960, D230); the level has no salute and shows no count");
        assertTrue(level("forest-4").hasBossEncounter());
    }

    @Test void theTotalsAreWhatTheMapsHold() {
        assertEquals(new LevelFinds(0, 1, 0, 3), level("forest-1").finds()); // one coin a cave (D305): the tree room, the hive cave, the tree cave
        assertEquals(new LevelFinds(0, 2, 0, 3), level("forest-2").finds()); // the canopy, the verge den, the weir den
        assertTrue(level("forest-1").finds().showsPages() && level("forest-1").finds().showsCoins());
    }

    @Test void aLevelWalkedAndEmptiedCountsEverything() {
        Level one = level("forest-1");
        walkAndTake(one, true);
        assertEquals(new LevelFinds(1, 1, 3, 3), one.finds());
    }

    @Test void theCavesAreCountedWithTheirLevel() {
        Level without = level("forest-2");
        walkAndTake(without, false);
        assertEquals(new LevelFinds(1, 2, 1, 3), without.finds(), "the burrow cave's page and the verge and weir dens' coins are not on the main way");
        h.game().artifacts().clear();
        Level with = level("forest-2");
        walkAndTake(with, true);
        assertEquals(new LevelFinds(2, 2, 3, 3), with.finds(), "with the side rooms taken the level is whole");
    }

    @Test void whatIsFoundChangesAsThingsAreTaken() {
        Level level = level("forest-1");
        assertEquals(0, level.finds().pagesFound() + level.finds().coinsFound());
        int rooms = 0;
        int[] pages = new int[1];
        for (;;) {
            pages[0] += take(level, ItemType.PAGE);
            level.keepPickups();
            assertEquals(pages[0], level.finds().pagesFound(), "pages found so far, after room " + rooms);
            if (!level.hasNextRoom()) break;
            level.enterNextRoom(fresh());
            rooms++;
        }
        assertEquals(1, pages[0]);
        assertEquals(0, level.finds().coinsFound(), "no coin was taken");
    }

    @Test void whatWaitsForARoomExitIsNotCountedUntilItIsSecured() {
        Level level = level("forest-1");
        for (;;) { if (take(level, ItemType.COIN) > 0) break; level.enterNextRoom(fresh()); }
        assertEquals(0, level.finds().coinsFound(), "provisional: a death would take it back");
        level.keepPickups(); // what the checkpoint does before the salute (Player.reachedCheckpoint)
        assertEquals(1, level.finds().coinsFound());
    }

    @Test void aNewLevelStartsAtNothingEvenWithEarlierPagesHeld() {
        Level one = level("forest-1");
        walkAndTake(one, true);
        assertEquals(1, one.finds().pagesFound());
        Level two = level("forest-2");
        assertEquals(0, two.finds().pagesFound(), "forest-1's page is not forest-2's");
    }

    @Test void aStalePageIdInTheSaveNeverMakesFoundExceedTotal() {
        Level one = level("forest-1");
        walkAndTake(one, true);
        h.game().artifacts().collectPage("forest-1", new com.jlogicsoftware.kimeria.RoomObject("forest-1-mob", 999_999), 1); // an id the map no longer holds, as an old room save may carry
        h.game().artifacts().keepRoom();
        LevelFinds finds = one.finds();
        assertEquals(finds.pagesTotal(), finds.pagesFound(), "the stale id is not one of the map's pages");
    }
}
