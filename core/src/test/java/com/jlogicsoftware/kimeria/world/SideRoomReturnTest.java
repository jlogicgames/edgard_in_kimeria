package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.effects.PortalFx;
import com.jlogicsoftware.kimeria.effects.Shaders;
import com.jlogicsoftware.kimeria.effects.SoftDot;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * #872, D205: after {@link SideRoomReturn#DEATHS} deaths in a row in one stay in a side room a violet return portal grows at the left of the room and leads where the
 * room's own exit leads. The fixture {@code decoy-test} for the rules, the real maps for the three caves (positions, reach and the clear start).
 */
class SideRoomReturnTest {
    private static final float STEP = HeadlessLevelHarness.STEP;
    private final HeadlessLevelHarness h = new HeadlessLevelHarness();

    @BeforeEach void setUp() { h.setUp(); h.playSounds = true; }
    @AfterEach void tearDown() { Shaders.dispose(); SoftDot.dispose(); h.restoreGlobals(); }

    private Player fresh() { return new Player(h.assets(), h.game(), 0, 0); }

    private static void stand(Level level, Rectangle r) {
        level.player.position.set(r.x + r.width / 2 - Player.BODY_OFFSET_X - Player.BODY_WIDTH / 2f, r.y + r.height / 2 - Player.BODY_OFFSET_Y - Player.BODY_HEIGHT / 2f);
    }

    /** The fixture's long room, then through its decoy into the side room. */
    private Level side() {
        Level level = h.roomOf("decoy-test", 0);
        enter(level);
        return level;
    }

    private void enter(Level level) {
        stand(level, level.roomLayout.decoyIn(0).rect());
        level.beginLeaving();
        level.enterNextRoom(fresh());
        assertTrue(level.inSideRoom());
    }

    /** One death as the game plays it: the level hears of it, then the room is rebuilt with a new hero. */
    private void die(Level level, int times) {
        for (int i = 0; i < times; i++) { level.playerDied(); level.resetCurrentRoom(fresh()); }
    }

    private static void run(Level level, float seconds) { for (float t = 0; t < seconds; t += STEP) level.update(STEP); }

    private static Rectangle back(Level level) { return level.roomLayout.decoyNamed(level.currentRoomName()).back(); }

    private long opened() { return h.sounds.stream().filter("portal_open"::equals).count(); }

    @Test void fourteenDeathsOpenNothingAndTheFifteenthDoes() {
        Level level = side();
        die(level, SideRoomReturn.DEATHS - 1);
        run(level, 2);
        assertEquals(14, level.sideRoomReturn().deaths());
        assertFalse(level.returnPortal().placed(), "no portal at 14 deaths");
        assertFalse(level.returnPortalLive());
        stand(level, back(level));
        assertFalse(level.atRoomExit() || level.atReturnPortal(), "and nothing to walk into");
        assertEquals(0, opened());

        die(level, 1);
        assertTrue(level.returnPortal().placed() && level.returnPortal().dormant(), "the room rebuilt for the 16th try holds the portal, not yet shown");
        assertEquals(0, opened());
        level.update(STEP);
        assertEquals(1, opened(), "it opens as play resumes, with the portal's sound");
        assertTrue(level.returnPortal().growing() && !level.returnPortal().dormant());
        assertFalse(level.returnPortal().decoy() || level.returnPortal().levelEnd(), "the violet portal of D123");
    }

    @Test void itGrowsFromItsCentreAndIsLiveOnlyWhenFullyGrown() {
        Level level = side();
        die(level, SideRoomReturn.DEATHS);
        level.update(STEP);
        stand(level, back(level));
        run(level, PortalFx.GROW_SECONDS - .2f);
        assertTrue(level.returnPortal().growing());
        assertTrue(level.returnPortal().scale() < 1f && level.returnPortal().scale() > PortalFx.GROW_FROM);
        assertFalse(level.atRoomExit(), "growing: not live yet");
        run(level, .3f);
        assertTrue(level.returnPortal().grown());
        assertTrue(level.returnPortalLive());
        assertTrue(level.atRoomExit() && level.atReturnPortal(), "fully grown: the exit of the room");
        assertEquals(1, opened(), "the sound plays once");
        Rectangle r = back(level);
        assertEquals(r.x + r.width / 2, level.returnPortal().centreX(), .01f, "centred on its rectangle, like a room exit");
    }

    @Test void aDeathHalfwayThroughTheGrowLeavesItLiveAtOnceOnTheNextTry() {
        Level level = side();
        die(level, SideRoomReturn.DEATHS);
        run(level, PortalFx.GROW_SECONDS / 2);
        assertTrue(level.returnPortal().growing());
        assertFalse(level.returnPortalLive());
        die(level, 1);
        assertTrue(level.returnPortalLive(), "the way back is open: a death mid-grow does not shut it or make him wait again");
        assertTrue(level.returnPortal().grown());
        assertEquals(1, opened());
    }

    @Test void itLeadsWhereTheRoomsOwnExitLeadsAndTheLongRoomIsAsHeLeftIt() {
        Level level = h.roomOf("decoy-test", 0);
        enter(level);
        h.sounds.clear();
        die(level, SideRoomReturn.DEATHS);
        run(level, 1.2f);
        stand(level, back(level));
        assertTrue(level.atRoomExit());
        level.beginLeaving();
        assertTrue(h.sounds.contains("decoy_return"), "the leave has the room exit's sound: " + h.sounds);
        level.enterNextRoom(fresh());
        assertEquals("long", level.currentRoomName());
        assertFalse(level.inSideRoom());
        assertEquals(List.of("side", ""), h.sideTrips, "the save's side-trip mark is written and cleared exactly as by the room's own exit");
        Rectangle decoy = level.roomLayout.decoyIn(0).rect();
        assertTrue(level.player.centerX() < decoy.x, "beside the decoy, as the real portal puts him");
        assertFalse(level.returnPortal().placed(), "no return portal in the long room");
    }

    @Test void onceOpenItStaysAndIsFullSizeFromTheFirstFrameOfEveryLaterTry() {
        Level level = side();
        die(level, SideRoomReturn.DEATHS);
        run(level, 1.2f);
        assertTrue(level.returnPortalLive());
        die(level, 1);
        assertTrue(level.returnPortal().grown(), "full size at once");
        assertTrue(level.returnPortalLive(), "and live at once");
        level.update(STEP);
        assertEquals(1, opened(), "it does not open (or sound) again");
        die(level, 5);
        assertTrue(level.returnPortal().grown());
    }

    @Test void theCountIsPerStayAndLeavingByAnyPortalClearsIt() {
        Level level = side();
        die(level, SideRoomReturn.DEATHS - 1);
        // leave by the room's own exit, enter again: 14 more deaths are 14, not 28
        stand(level, level.roomLayout.rooms.get(level.roomLayout.linearCount).exit());
        level.beginLeaving();
        level.enterNextRoom(fresh());
        assertEquals("long", level.currentRoomName());
        assertEquals(0, level.sideRoomReturn().deaths(), "leaving cleared the count");
        enter(level);
        assertEquals(0, level.sideRoomReturn().deaths(), "a new visit starts at 0");
        die(level, SideRoomReturn.DEATHS - 1);
        run(level, 2);
        assertFalse(level.returnPortal().placed(), "14 of this stay, not 28 in all");
        // open it, leave by it, enter again: closed
        die(level, 1);
        run(level, 1.2f);
        stand(level, back(level));
        level.beginLeaving();
        level.enterNextRoom(fresh());
        enter(level);
        assertFalse(level.sideRoomReturn().open());
        assertFalse(level.returnPortal().placed(), "a new visit meets the room as the first one did");
        assertFalse(level.returnPortalLive());
    }

    @Test void deathsInTheLongRoomAreNotCountedAndAFreshLevelStartsAtZero() {
        Level level = h.roomOf("decoy-test", 0);
        die(level, 30);
        assertEquals(0, level.sideRoomReturn().deaths());
        enter(level);
        die(level, SideRoomReturn.DEATHS - 1);
        run(level, 1);
        assertFalse(level.returnPortal().placed(), "the long room's deaths did not count");
        Level again = h.roomOf("decoy-test", 0); // Restart Level builds a new Level
        enter(again);
        assertEquals(0, again.sideRoomReturn().deaths());
        assertFalse(again.sideRoomReturn().open());
    }

    @Test void openingTheWayBackTouchesNoSaveAndNoPickup() {
        Level level = side();
        int items = h.game().artifacts().items().size();
        die(level, SideRoomReturn.DEATHS);
        run(level, 1.5f);
        assertEquals(List.of("side"), h.sideTrips, "the save mark says only that he is in the side room");
        assertEquals(items, h.game().artifacts().items().size());
        assertTrue(level.inSideRoom() && level.currentRoomName().equals("side"), "the hero is still in the side room until he walks in");
    }

    @Test void aSideRoomWithoutAReturnPortalFailsToLoad() {
        assertThrows(RuntimeException.class, () -> h.roomOf("decoy-no-return-test", 0));
    }

    // ---- the caves of the shipped maps ----

    private Level den(String map, String longRoom, String den) {
        Level level = h.room(map, longRoom);
        stand(level, level.roomLayout.decoys.stream().filter(d -> d.side().equals(den)).findFirst().orElseThrow().rect());
        level.beginLeaving();
        level.enterNextRoom(fresh());
        assertEquals(den, level.currentRoomName());
        return level;
    }

    private void denOpensAtTheLeftAndTheHeroWalksIn(String map, String longRoom, String den, float expectedX, float expectedRight) {
        Level level = den(map, longRoom, den);
        Rectangle room = level.ground.bounds(), back = back(level);
        assertEquals(expectedX, back.x - room.x, .01f, den + ": at the left, flush with the wall");
        assertEquals(expectedRight, back.x + back.width - room.x, .01f);
        assertEquals(256, back.y, .01f);
        assertEquals(48, back.height, .01f);
        float startBodyX = level.roomLayout.rooms.get(level.roomLayout.decoyNamed(den).sideRoom()).entrance().x + Player.BODY_OFFSET_X;
        assertTrue(startBodyX - (back.x + back.width) >= 24, den + ": at least 24 px from the start body");
        die(level, SideRoomReturn.DEATHS - 1);
        assertFalse(level.returnPortal().placed(), den + ": not at 14");
        die(level, 1);
        assertTrue(level.returnPortal().placed(), den + ": at 15");
        run(level, 1.2f);
        assertTrue(level.returnPortalLive());
        assertFalse(level.atRoomExit(), den + ": the hero at his start is clear of it and of the exit");
        // walks left from the start with the real controls and is taken in
        float before = level.player.position.x;
        boolean in = false;
        for (int f = 0; f < 240 && !in; f++) {
            h.held.clear(); h.pressed.clear(); h.held.add(Input.Keys.A);
            level.update(STEP);
            in = level.atRoomExit();
        }
        h.held.clear();
        assertTrue(in, den + ": walking left reaches the portal (from x " + before + ")");
        assertTrue(level.atReturnPortal());
        level.beginLeaving();
        level.enterNextRoom(fresh());
        assertEquals(longRoom, level.currentRoomName());
        assertEquals(List.of(den, ""), h.sideTrips.subList(h.sideTrips.size() - 2, h.sideTrips.size()));
    }

    @Test void theGuardCaveOpensItsWayBackAtTheLeft() { denOpensAtTheLeftAndTheHeroWalksIn("forest-1", "forest-1-guard", "forest-1-guard-cave", 16, 24); }
    @Test void theHiveCaveOpensItsWayBackAtTheLeft() { denOpensAtTheLeftAndTheHeroWalksIn("forest-1", "forest-1-hive", "forest-1-hive-cave", 16, 24); }
    @Test void theTreeCaveOpensItsWayBackAtTheLeft() { denOpensAtTheLeftAndTheHeroWalksIn("forest-1", "forest-1-tree", "forest-1-tree-cave", 16, 24); }
    @Test void theWeirDenOpensItsWayBackAtTheLeft() { denOpensAtTheLeftAndTheHeroWalksIn("forest-2", "forest-weir", "forest-weir-den", 16, 24); }

    @Test void theCopseDenOpensItsWayBackAtTheLeft() { denOpensAtTheLeftAndTheHeroWalksIn("forest-3", "forest-copse", "forest-copse-den", 16, 24); }

    @Test void theForkDenOpensItsWayBackAtTheLeft() { denOpensAtTheLeftAndTheHeroWalksIn("forest-3", "forest-fork", "forest-fork-den", 16, 32); }
}
