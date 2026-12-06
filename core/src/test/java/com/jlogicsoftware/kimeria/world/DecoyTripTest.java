package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.effects.Shaders;
import com.jlogicsoftware.kimeria.effects.SoftDot;
import com.jlogicsoftware.kimeria.entity.items.Collectable;
import com.jlogicsoftware.kimeria.entity.items.ItemType;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.effects.Torch;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * D205 (#854): the decoy portal leads to a one-screen side room and back. The fixture map {@code decoy-test}: a long room with a decoy on a ledge above its floor route,
 * a room after it, and the side room below with its own portal. The long room holds a torch and a Mushroom; the side room a Bat and a fireball refill.
 */
class DecoyTripTest {
    private static final String MAP = "decoy-test";
    private static final float STEP = HeadlessLevelHarness.STEP;
    private final HeadlessLevelHarness harness = new HeadlessLevelHarness();

    @BeforeEach void setUp() { harness.setUp(); harness.playSounds = true; }
    @AfterEach void tearDown() { Shaders.dispose(); SoftDot.dispose(); harness.restoreGlobals(); }

    private Player fresh() { return new Player(harness.assets(), harness.game(), 0, 0); }
    private Level open() { return harness.roomOf(MAP, 0); }

    /** Puts the hero's body centre on the middle of {@code r}. */
    private static void stand(Level level, Rectangle r) {
        level.player.position.set(r.x + r.width / 2 - Player.BODY_OFFSET_X - Player.BODY_WIDTH / 2f, r.y + r.height / 2 - Player.BODY_OFFSET_Y - Player.BODY_HEIGHT / 2f);
    }

    private static Rectangle decoyRect(Level level) { return level.roomLayout.decoyIn(0).rect(); }

    private void enterDecoy(Level level) {
        stand(level, decoyRect(level));
        assertTrue(level.atDecoy(), "the hero stands in the decoy");
        assertFalse(level.atRoomExit());
        level.beginLeaving();
        level.enterNextRoom(fresh());
    }

    private void leaveSideRoom(Level level) {
        var exit = level.roomLayout.rooms.get(level.roomLayout.linearCount).exit();
        stand(level, exit);
        assertTrue(level.atRoomExit(), "the side room's own portal");
        level.beginLeaving();
        level.enterNextRoom(fresh());
    }

    private Collectable find(Level level, ItemType type) {
        return level.objects.stream().filter(Collectable.class::isInstance).map(Collectable.class::cast).filter(c -> c.type() == type).findFirst().orElse(null);
    }

    private Torch torch(Level level) {
        return level.objects.stream().filter(Torch.class::isInstance).map(Torch.class::cast).findFirst().orElseThrow();
    }

    // ---- the layout ----

    @Test void theSideRoomIsKeptOutOfTheLinearRoomList() {
        Level level = open();
        RoomLayout layout = level.roomLayout;
        assertEquals(3, layout.rooms.size());
        assertEquals(2, layout.linearCount);
        assertFalse(layout.isSide(0));
        assertFalse(layout.isSide(1));
        assertTrue(layout.isSide(2));
        assertEquals(1, layout.decoys.size());
        assertEquals(0, layout.decoyIn(0).longRoom());
        assertEquals(2, layout.decoyIn(0).sideRoom());
        assertEquals(layout.decoyIn(0), layout.decoyTo(2));
        assertNull(layout.decoyIn(1));
        assertNotNull(layout.decoyNamed("side"));
        assertNull(layout.decoyNamed("ghost"));
        assertTrue(level.hasNextRoom(), "the long room goes on to the room after it");
        level.enterNextRoom(fresh());
        assertEquals("after", level.currentRoomName());
        assertFalse(level.hasNextRoom(), "the side room is never the next room");
    }

    @Test void aMapWithABrokenSideRoomFailsToLoad() {
        for (String bad : List.of("decoy-bad-start-test", "decoy-orphan-test", "decoy-no-start-test", "decoy-outside-test", "decoy-no-return-test"))
            assertThrows(RuntimeException.class, () -> harness.roomOf(bad, 0), bad);
    }

    @Test void theDecoyAndTheRealExitDoNotShareADoor() {
        Level level = open();
        stand(level, decoyRect(level));
        assertTrue(level.atDecoy());
        assertFalse(level.atRoomExit());
        level.player.position.set(level.roomLayout.rooms.get(0).exit().x, level.roomLayout.rooms.get(0).exit().y);
        assertTrue(level.atRoomExit());
        assertFalse(level.atDecoy());
        assertTrue(level.decoyPortal().placed() && level.decoyPortal().decoy(), "the side-room portal is placed, red, from the room's first frame");
        assertTrue(level.portal().placed() && !level.portal().decoy(), "the real exit stays violet");
    }

    // ---- the trip ----

    @Test void theDecoyLeadsToTheSideRoomAndTheReturnGoesBackToTheSameState() {
        Level level = open();
        Torch lamp = torch(level);
        lamp.toggleFire(true);
        Collectable mushroom = find(level, ItemType.MUSHROOM);
        mushroom.collideWithPlayer();
        assertTrue(harness.game().artifacts().items().stream().anyMatch(p -> p.type() == ItemType.MUSHROOM));
        level.rangedStock.restore(2);
        int mushrooms = harness.game().artifacts().items().size();

        enterDecoy(level);
        assertEquals("side", level.currentRoomName());
        assertTrue(level.inSideRoom());
        assertEquals("side", level.sideRoomName());
        assertEquals(List.of("side"), harness.sideTrips, "the game hears of the trip");
        assertFalse(level.hasNextRoom());
        assertFalse(level.healerAhead());
        assertTrue(harness.sounds.contains("decoy_enter"), harness.sounds.toString());
        assertEquals(2, level.rangedStock.count(), "the ammunition goes in with the hero");
        assertNull(find(level, ItemType.MUSHROOM), "the long room's pickup is not in the side room");
        assertNotNull(find(level, ItemType.BAT));

        find(level, ItemType.BAT).collideWithPlayer();
        level.objects.stream().filter(o -> o instanceof com.jlogicsoftware.kimeria.entity.items.FireballRefill).findFirst().ifPresent(o -> ((com.jlogicsoftware.kimeria.entity.items.FireballRefill) o).collideWithPlayer());
        int ammoInSide = level.rangedStock.count();

        leaveSideRoom(level);
        assertEquals("long", level.currentRoomName());
        assertFalse(level.inSideRoom());
        assertEquals(List.of("side", ""), harness.sideTrips);
        assertTrue(harness.sounds.contains("decoy_return"), harness.sounds.toString());
        assertTrue(torch(level).isBurning(), "the lit torch is as the hero left it");
        assertNull(find(level, ItemType.MUSHROOM), "the Mushroom he held is not on the floor again");
        assertEquals(mushrooms + 1, harness.game().artifacts().items().size(), "the Mushroom is still his and the side room's Bat is secured");
        assertEquals(ammoInSide, level.rangedStock.count(), "a charge won in the side room is his");
        Rectangle decoy = decoyRect(level);
        assertTrue(level.player.centerX() < decoy.x && Math.abs(level.player.centerX() - decoy.x) < 160, "he stands beside the decoy, not in it");
        assertFalse(level.atDecoy(), "and does not go straight back");
        for (int i = 0; i < 30; i++) level.update(STEP);
        assertFalse(level.atDecoy());
    }

    @Test void aDeathInTheSideRoomReplaysTheSideRoomAndRollsItsPickupsBack() {
        Level level = open();
        level.rangedStock.restore(1);
        enterDecoy(level);
        Collectable bat = find(level, ItemType.BAT);
        bat.collideWithPlayer();
        level.objects.stream().filter(o -> o instanceof com.jlogicsoftware.kimeria.entity.items.FireballRefill).findFirst().ifPresent(o -> ((com.jlogicsoftware.kimeria.entity.items.FireballRefill) o).collideWithPlayer());
        assertEquals(2, level.rangedStock.count());
        level.resetCurrentRoom(fresh());
        assertEquals("side", level.currentRoomName(), "a death in the side room stays in it");
        assertTrue(level.inSideRoom());
        assertEquals(1, level.rangedStock.count(), "the refill is rolled back with the room");
        assertNotNull(find(level, ItemType.BAT), "and the Bat is there to be picked up again");
        assertTrue(harness.game().artifacts().items().stream().noneMatch(p -> p.type() == ItemType.BAT), "provisional until the return");
        assertEquals(List.of("side"), harness.sideTrips, "still in the side room: nothing was said about leaving it");
        leaveSideRoom(level);
        assertEquals("long", level.currentRoomName());
        assertEquals(1, level.rangedStock.count());
    }

    @Test void aDeathInTheLongRoomAfterTheReturnResetsItAsDThreeSays() {
        Level level = open();
        Torch lamp = torch(level);
        lamp.toggleFire(true);
        find(level, ItemType.MUSHROOM).collideWithPlayer();
        enterDecoy(level);
        find(level, ItemType.BAT).collideWithPlayer();
        leaveSideRoom(level);
        assertTrue(torch(level).isBurning());
        level.resetCurrentRoom(fresh());
        assertEquals("long", level.currentRoomName());
        assertFalse(torch(level).isBurning(), "the long room is reset as it was on its first entry: the lever's work is undone");
        assertNotNull(find(level, ItemType.MUSHROOM), "its pickup is back on the floor");
        assertEquals(64, level.player.position.x, 0.01f, "the hero restarts at the room's normal start, never at the decoy");
        assertEquals(272, level.player.position.y, 0.01f);
        assertTrue(harness.game().artifacts().items().stream().anyMatch(p -> p.type() == ItemType.BAT), "what the side room secured is kept");
        assertTrue(harness.game().artifacts().items().stream().noneMatch(p -> p.type() == ItemType.MUSHROOM), "the long room's provisional pickup is lost with the room");
    }

    @Test void theSecondVisitToTheDecoyIsAFreshSideRoom() {
        Level level = open();
        enterDecoy(level);
        find(level, ItemType.BAT).collideWithPlayer();
        leaveSideRoom(level);
        enterDecoy(level);
        assertNull(find(level, ItemType.BAT), "the Bat was secured on the first visit and stays taken");
        leaveSideRoom(level);
        assertEquals("long", level.currentRoomName());
    }

    @Test void theRoomAfterIsStillReachedThroughTheRealExitAfterATrip() {
        Level level = open();
        enterDecoy(level);
        leaveSideRoom(level);
        stand(level, level.roomLayout.rooms.get(0).exit());
        assertTrue(level.atRoomExit());
        level.beginLeaving();
        assertFalse(level.decoyLeaving());
        level.enterNextRoom(fresh());
        assertEquals("after", level.currentRoomName());
        assertEquals(List.of("side", ""), harness.sideTrips);
    }

    @Test void theRequiredRouteAlongTheFloorNeverTouchesTheDecoy() {
        Level level = open();
        float floorTop = 320;
        for (float x = 64; x <= 880; x += 4) {
            level.player.position.set(x, floorTop - Player.BODY_OFFSET_Y - Player.BODY_HEIGHT);
            assertFalse(level.atDecoy(), "x " + x + ": the floor route passes under the ledge");
        }
    }

    // ---- continue ----

    @Test void continueInASideRoomOpensTheLongRoomBesideTheDecoy() {
        Level level = open();
        assertTrue(level.startAtDecoy("side", fresh()));
        assertEquals("long", level.currentRoomName());
        assertEquals(400, level.player.position.x, 0.01f);
        assertEquals(208, level.player.position.y, 0.01f);
        assertFalse(level.atDecoy());
        assertNotNull(find(level, ItemType.MUSHROOM), "the room is as authored: a Continue never carries a pickup");
        assertFalse(torch(level).isBurning());
        assertFalse(level.startAtDecoy("ghost", fresh()), "a map that lost the side room just starts at its first room");
        assertEquals("long", level.currentRoomName());
    }

    @Test void aDeathAfterAContinueRespawnsAtTheLongRoomsStartAndNotAtTheDecoy() {
        Level level = open();
        level.startAtDecoy("side", fresh());
        level.resetCurrentRoom(fresh());
        assertEquals("long", level.currentRoomName());
        assertEquals(64, level.player.position.x, 0.01f, "the normal RoomStart (D205)");
        assertEquals(272, level.player.position.y, 0.01f);
        assertNotEquals(level.roomLayout.decoyIn(0).start().x, level.player.position.x);
    }

    @Test void theRedRippleAndTheSoundsBelongToTheTripOnly() {
        Level level = open();
        stand(level, level.roomLayout.rooms.get(0).exit());
        level.beginLeaving();
        assertTrue(harness.sounds.isEmpty(), "the real exit makes no side-trip sound: " + harness.sounds);
        assertFalse(level.roomRipple().red());
        level.cancelLeaving();
        stand(level, decoyRect(level));
        level.beginLeaving();
        assertTrue(level.decoyLeaving());
        assertTrue(level.roomRipple().red(), "the entry ripple is red");
        level.cancelLeaving();
        assertFalse(level.decoyLeaving());
        assertFalse(level.roomRipple().red());
    }

    @Test void restartingTheLevelClearsEverythingATripSetAside() {
        Level level = open();
        find(level, ItemType.MUSHROOM).collideWithPlayer();
        enterDecoy(level);
        harness.game().artifacts().restartLevel();
        Level again = open();
        assertEquals("long", again.currentRoomName());
        assertFalse(again.inSideRoom());
        assertNotNull(find(again, ItemType.MUSHROOM), "a restart gives the level back as authored");
        assertTrue(harness.game().artifacts().items().isEmpty());
        assertEquals(Set.of(), again.keptPickups());
    }

    // ---- a decoy in a later room (D205: Continue skips the earlier rooms) ----

    private static final String LATER = "decoy-later-test";

    @Test void aTripFromALaterRoomReturnsToThatRoomAndLeavesTheEarlierOnesAlone() {
        Level level = harness.roomOf(LATER, 1);
        assertEquals("long", level.currentRoomName());
        assertEquals(1, level.roomLayout.decoyIn(1).longRoom());
        assertNull(level.roomLayout.decoyIn(0));
        torch(level).toggleFire(true);
        stand(level, level.roomLayout.decoyIn(1).rect());
        level.beginLeaving();
        level.enterNextRoom(fresh());
        assertEquals("side", level.currentRoomName());
        leaveSideRoom(level);
        assertEquals("long", level.currentRoomName(), "back in the room that holds the decoy, not the first room");
        assertTrue(torch(level).isBurning());
        assertTrue(level.hasNextRoom());
        stand(level, level.roomLayout.rooms.get(1).exit());
        level.beginLeaving();
        level.enterNextRoom(fresh());
        assertEquals("after", level.currentRoomName());
    }

    /** What D205 records: a Continue opens the decoy's room without the earlier rooms' visits, kept pickups or tale, as a Continue always skips the earlier rooms. */
    @Test void continueInALaterRoomOpensItAsAuthoredWithNothingFromTheEarlierRooms() {
        Level level = harness.roomOf(LATER, 0);
        assertEquals("intro", level.currentRoomName());
        assertTrue(level.startAtDecoy("side", fresh()));
        assertEquals("long", level.currentRoomName());
        assertTrue(level.keptPickups().isEmpty(), "no pickup of an earlier room is kept");
        assertNotNull(find(level, ItemType.MUSHROOM));
        assertEquals(level.roomLayout.decoyIn(1).start().x, level.player.position.x, 0.01f);
        assertFalse(level.atDecoy());
        level.resetCurrentRoom(fresh());
        assertEquals("long", level.currentRoomName());
        assertEquals(level.roomLayout.rooms.get(1).entrance().x, level.player.position.x, 0.01f, "a death respawns at the long room's own start");
        stand(level, level.roomLayout.decoyIn(1).rect());
        level.beginLeaving();
        level.enterNextRoom(fresh());
        leaveSideRoom(level);
        assertEquals("long", level.currentRoomName(), "and a trip from it works as in any room");
    }
}
