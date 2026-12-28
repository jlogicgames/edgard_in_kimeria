package com.jlogicsoftware.kimeria.world;

import com.jlogicsoftware.kimeria.effects.PortalFx;
import com.jlogicsoftware.kimeria.effects.RoomRippleFx;
import com.jlogicsoftware.kimeria.effects.Shaders;
import com.jlogicsoftware.kimeria.effects.SoftDot;
import com.jlogicsoftware.kimeria.entity.environment.CollisionBlock;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * #552, #553 (D123): every room exit of every shipped map has a portal on it, and the portal and the room-change ripple are cosmetic: the
 * hero, the exit trigger and the room's pickups behave identically with and without them.
 */
class PortalPerExitTest {
    private static final String[] MAPS = {"forest-0", "forest-1", "forest-2", "forest-3", "forest-4"};
    private static final float STEP = HeadlessLevelHarness.STEP;
    private final HeadlessLevelHarness harness = new HeadlessLevelHarness();

    @BeforeEach void setUp() { harness.setUp(); }
    @AfterEach void tearDown() { Shaders.dispose(); SoftDot.dispose(); harness.restoreGlobals(); }

    @Test void everyRoomExitOfEveryShippedMapHasAPortalOnIt() {
        int exits = 0, gated = 0;
        java.util.Map<String, Integer> perMap = new java.util.LinkedHashMap<>();
        for (String map : MAPS) {
            int before = exits;
            Level level = harness.roomOf(map, 0);
            do {
                boolean hasExit = level.hasNextRoom();
                assertEquals(hasExit, level.portal().placed() && !level.portal().levelEnd(), map + " room " + level.currentRoomName() + ": a violet portal exactly where there is an exit");
                if (hasExit) {
                    exits++;
                    if (level.exitGated()) { // #852, D206: a lever-gated exit has its place but shows and does nothing until the lever is pulled
                        gated++;
                        assertTrue(level.portal().dormant() && level.exitDormant(), map + " " + level.currentRoomName() + ": a gated exit starts dormant");
                        var heroAtGate = level.player;
                        heroAtGate.position.set(level.portal().centreX() - heroAtGate.size.x / 2, level.portal().centreY() - heroAtGate.size.y / 2);
                        assertFalse(level.atRoomExit(), map + " " + level.currentRoomName() + ": a dormant exit does nothing");
                        level.activateTrigger(level.triggers.get(0));
                        for (int i = 0; i < Math.round((LeverMagic.WAVE_MAX_SECONDS + PortalFx.GROW_SECONDS) / STEP) + 2; i++) level.update(STEP);
                        assertTrue(level.portal().grown() && !level.portal().dormant(), map + " " + level.currentRoomName() + ": the pull opened the portal");
                    }
                    // The hero standing on the portal's centre is at the exit: the portal is on the RoomExit trigger.
                    var body = level.player;
                    float hx = body.size.x / 2, hy = body.size.y / 2;
                    body.position.set(level.portal().centreX() - hx, level.portal().centreY() - hy);
                    assertTrue(level.atRoomExit(), map + " " + level.currentRoomName() + ": a hero at the portal's centre is at the exit");
                    level.enterNextRoom(new com.jlogicsoftware.kimeria.entity.player.Player(harness.assets(), harness.game(), 0, 0));
                }
            } while (level.hasNextRoom());
            assertTrue(!level.portal().placed() || level.portal().levelEnd(), map + ": the last room has no room-exit portal");
            perMap.put(map, exits - before);
        }
        assertEquals(java.util.Map.of("forest-0", 5, "forest-1", 11, "forest-2", 13, "forest-3", 15, "forest-4", 18), perMap, "exits per shipped map (a side room is not walked here, D205); a new room must bring its portal");
        assertEquals(1, gated, "one lever-gated exit, in forest-gate (#852)");
    }

    /**
     * #1244: a portal stands on the floor under it, neither sunk into the earth nor hanging over it: every room exit, level end, side-room portal, way out of a side
     * room and return portal of the shipped levels. World Y grows downward: the oval's lowest point is its centre plus its half height.
     */
    @Test void everyPortalOfEveryShippedRoomStandsOnItsFloor() {
        List<String> off = new ArrayList<>();
        int exits = 0, ends = 0, decoys = 0, sides = 0;
        for (String map : MAPS) {
            Level level = harness.roomOf(map, 0);
            int rooms = level.roomLayout.linearCount;
            for (int i = 0; i < rooms; i++) {
                if (i > 0) level.enterNextRoom(freshHero());
                if (level.portal().placed()) { if (level.portal().levelEnd()) ends++; else exits++; standsOnItsFloor(level, level.portal(), "exit", off); }
                if (level.decoyPortal().placed()) { decoys++; standsOnItsFloor(level, level.decoyPortal(), "side-room portal", off); }
            }
            for (RoomLayout.Decoy decoy : level.roomLayout.decoys) {
                Level side = harness.roomOf(map, decoy.longRoom());
                if (decoy.den()) side.dropIntoDen(freshHero());
                else {
                    decoys--; // each was seen in its long room
                    Player body = side.player;
                    body.position.set(decoy.rect().x + (decoy.rect().width - body.size.x) / 2, decoy.rect().y + decoy.rect().height - body.size.y);
                    side.beginLeaving();
                    side.enterNextRoom(freshHero());
                }
                assertEquals(decoy.side(), side.currentRoomName());
                sides++;
                standsOnItsFloor(side, side.portal(), "way out", off);
                PortalFx back = new PortalFx();
                back.place(decoy.back().x, decoy.back().y, decoy.back().width, decoy.back().height); // it grows only after many deaths (#872)
                standsOnItsFloor(side, back, "return portal", off);
            }
        }
        assertEquals(List.of(), off);
        assertEquals(62, exits, "room exits looked at, as many as the first test counts");
        assertEquals(4, ends, "level ends looked at; the boss's portal opens after the kill (theBossLevelOpensItsAmberPortalWhenTheBossIsDead)");
        assertEquals(0, decoys, "a side-room portal for every side room but the dens");
        assertTrue(sides > 15, sides + " side rooms were looked at");
    }

    private Player freshHero() { return new Player(harness.assets(), harness.game(), 0, 0); }

    private static void standsOnItsFloor(Level level, PortalFx portal, String what, List<String> off) {
        float floor = Float.MAX_VALUE;
        for (CollisionBlock block : level.ground.collisionBlocks)
            if (block.getX() <= portal.centreX() && portal.centreX() < block.getX() + block.getWidth() && block.getY() + block.getHeight() > portal.centreY()) floor = Math.min(floor, block.getY());
        float under = portal.centreY() + portal.radiusY() - floor;
        if (Math.abs(under) > .01f) off.add(level.currentRoomName() + ", " + what + ": " + under + " px under its floor");
    }

    /** #605: the last room of a level without a boss shows the amber level-end portal on its Checkpoint; the room portals stay violet. */
    @Test void theLevelEndOfABosslessLevelHasAnAmberPortalOnItsCheckpoint() {
        for (String map : new String[]{"forest-0", "forest-1", "forest-2"}) {
            Level level = harness.roomOf(map, 0);
            while (level.hasNextRoom()) {
                assertTrue(!level.portal().levelEnd(), map + ": a room exit is violet");
                level.enterNextRoom(new com.jlogicsoftware.kimeria.entity.player.Player(harness.assets(), harness.game(), 0, 0));
            }
            assertTrue(level.portal().placed() && level.portal().levelEnd(), map + ": the final room has the level-end portal");
            var cp = (com.jlogicsoftware.kimeria.entity.environment.Checkpoint) level.objects.stream().filter(o -> o instanceof com.jlogicsoftware.kimeria.entity.environment.Checkpoint).findFirst().orElseThrow();
            assertEquals(cp.position.x + cp.size.x / 2, level.portal().centreX(), 0.01f, map + ": on the Checkpoint");
            assertEquals(cp.position.y + cp.size.y, level.portal().centreY() + level.portal().radiusY(), 0.01f, map + ": standing on its bottom edge (#1244)");
            level.resetCurrentRoom(new com.jlogicsoftware.kimeria.entity.player.Player(harness.assets(), harness.game(), 0, 0));
            assertTrue(level.portal().levelEnd(), map + ": a retry keeps it");
        }
    }

    /** #605: the boss level shows the portal only once the boss is dead, at the right end of the room, on the floor. */
    @Test void theBossLevelOpensItsAmberPortalWhenTheBossIsDead() {
        Level level = harness.roomOf("forest-4", 0);
        while (level.hasNextRoom()) level.enterNextRoom(new com.jlogicsoftware.kimeria.entity.player.Player(harness.assets(), harness.game(), 0, 0));
        assertTrue(!level.portal().placed(), "no portal while the boss lives");
        level.bossDefeated();
        assertTrue(level.portal().placed() && level.portal().levelEnd());
        var room = level.ground.bounds();
        assertTrue(level.portal().centreX() > room.x + room.width - 64 && level.portal().centreX() < room.x + room.width);
        assertEquals(level.player.position.y + level.player.size.y, level.portal().centreY() + 24, 0.01f, "it stands on the floor the hero stands on");
        level.resetCurrentRoom(new com.jlogicsoftware.kimeria.entity.player.Player(harness.assets(), harness.game(), 0, 0));
        assertTrue(!level.portal().placed(), "a retry of the boss room clears it");
    }

    /** One room change of forest-1, with or without the effects, then a retry and a restart: what the player keeps must be identical. */
    private String scenario(boolean effects) {
        HeadlessLevelHarness h = new HeadlessLevelHarness();
        h.setUp();
        try {
            Level level = h.roomOf("forest-1", 0);
            for (int i = 0; i < 60; i++) level.update(STEP);
            level.recordPickup(7);                       // a provisional pickup, secured by the room change (kimeria-room-state)
            h.game().artifacts().collect("forest-1", new com.jlogicsoftware.kimeria.RoomObject(level.currentRoomName(), 7), com.jlogicsoftware.kimeria.entity.items.ItemType.BAT);
            StringBuilder out = new StringBuilder();
            if (effects) {
                level.beginLeaving();
                for (int i = 0; i < 12; i++) level.updateRoomChange(STEP);
                assertTrue(level.heroLeft(), "the hero has gone into the portal in the middle of the pause");
            }
            level.enterNextRoom(new com.jlogicsoftware.kimeria.entity.player.Player(h.assets(), h.game(), 0, 0));
            assertTrue(!level.heroLeft(), "the new room starts with the hero drawn");
            if (effects) for (int i = 0; i < 30; i++) level.updateRoomChange(STEP); // the fade-in
            assertTrue(!level.heroLeft(), "and the fade-in does not hide him again");
            snapshot(out, "entered", level, h);
            for (int i = 0; i < 40; i++) level.update(STEP);
            level.resetCurrentRoom(new com.jlogicsoftware.kimeria.entity.player.Player(h.assets(), h.game(), 0, 0)); // retry after a death (D3)
            assertTrue(!level.heroLeft());
            snapshot(out, "retry", level, h);
            h.game().artifacts().restartLevel();
            Level fresh = h.roomOf("forest-1", 0);                                                       // level restart
            snapshot(out, "restart", fresh, h);
            return out.toString();
        } finally {
            Shaders.dispose(); SoftDot.dispose(); h.restoreGlobals();
        }
    }

    private static void snapshot(StringBuilder out, String label, Level level, HeadlessLevelHarness h) {
        out.append(label).append(": room ").append(level.currentRoomName()).append(" kept ").append(new java.util.TreeSet<>(level.keptPickups()))
            .append(" hero ").append(level.player.position.x).append(',').append(level.player.position.y)
            .append(" exit ").append(level.atRoomExit()).append(" inventory ").append(h.game().artifacts().items().size()).append('\n');
    }

    /** #553 (D123): a real room change, a retry and a restart leave the same room, kept pickups, inventory and hero with the effects as without. */
    @Test void theRoomChangeEffectsLeaveTheStateIdenticalThroughChangeRetryAndRestart() {
        assertEquals(scenario(false), scenario(true));
    }

    /** The hero is hidden only by a leave: a fight's fade and the debug fade never begin one, and the fade-in of the next room does not hide him. */
    @Test void onlyALeaveHidesTheHeroAndTheNextRoomShowsHimAgain() {
        Level fight = harness.roomOf("forest-1", 0);
        for (int i = 0; i < 40; i++) fight.updateRoomChange(STEP); // the FIGHT path and the F6 fade run the fade's updates with no beginLeaving
        assertTrue(!fight.heroLeft());
        Level level = harness.roomOf("forest-1", 0);
        level.beginLeaving();
        for (int i = 0; i < 12; i++) level.updateRoomChange(STEP);
        assertTrue(level.heroLeft());
        level.enterNextRoom(new com.jlogicsoftware.kimeria.entity.player.Player(harness.assets(), harness.game(), 0, 0)); // the room switch
        for (int i = 0; i < 40; i++) level.updateRoomChange(STEP);                                                       // the fade-in
        assertTrue(!level.heroLeft(), "the hero is drawn after every room change");
        level.beginLeaving();
        level.cancelLeaving();
        for (int i = 0; i < 40; i++) level.updateRoomChange(STEP);
        assertTrue(!level.heroLeft(), "a cancelled change (the healer meeting) leaves him drawn");
    }

    /** The pause freezes the hero, and the keys he holds are polled state: a direction held through it carries him on as soon as the room starts. */
    @Test void aHeldDirectionSurvivesThePause() {
        Level level = harness.roomOf("forest-1", 0);
        for (int i = 0; i < 120; i++) level.update(STEP);
        harness.held.add(com.badlogic.gdx.Input.Keys.D);
        for (int i = 0; i < 20; i++) level.update(STEP);
        float before = level.player.position.x;
        level.player.resetJumpInput();
        level.beginLeaving();
        for (int i = 0; i < 12; i++) level.updateRoomChange(STEP);
        assertEquals(before, level.player.position.x, 0f, "the hero is frozen during the pause");
        for (int i = 0; i < 20; i++) level.update(STEP);
        assertTrue(level.player.position.x > before, "the held direction is still held after it");
        // the real case: the next room has a new Player, and the key is still down
        level.enterNextRoom(new com.jlogicsoftware.kimeria.entity.player.Player(harness.assets(), harness.game(), 0, 0));
        float arrived = level.player.position.x;
        for (int i = 0; i < 90; i++) level.update(STEP);
        assertTrue(level.player.position.x > arrived, "the new hero of the next room walks on with the key still held");
    }

    /** A jump key held through the pause makes no jump: the exit reset (as in the game) needs a fresh press. */
    @Test void aJumpHeldThroughThePauseNeedsAFreshPress() {
        Level level = harness.roomOf("forest-1", 0);
        for (int i = 0; i < 120; i++) level.update(STEP);
        float floor = level.player.position.y;
        harness.held.add(com.badlogic.gdx.Input.Keys.J);
        level.player.resetJumpInput();                 // what KimeriaGame does when the hero reaches the exit
        level.beginLeaving();
        for (int i = 0; i < 12; i++) level.updateRoomChange(STEP);
        for (int i = 0; i < 10; i++) level.update(STEP);
        assertEquals(floor, level.player.position.y, 0.01f, "no jump from a key that was already down");
        harness.held.remove(com.badlogic.gdx.Input.Keys.J);
        for (int i = 0; i < 3; i++) level.update(STEP);
        harness.held.add(com.badlogic.gdx.Input.Keys.J);
        for (int i = 0; i < 10; i++) level.update(STEP);
        assertTrue(level.player.position.y < floor - 1f, "a fresh press jumps");
    }

    @Test void enteringARoomPlaysTheRippleAndRetryDoesNot() {
        Level level = harness.roomOf("forest-1", 0);
        level.enterNextRoom(new com.jlogicsoftware.kimeria.entity.player.Player(harness.assets(), harness.game(), 0, 0));
        assertTrue(level.roomRipple().heroUnseen(), "the hero is not drawn before the ripple brings him (#606)");
        for (int i = 0; i < Math.round(RoomRippleFx.ENTER_DELAY_SECONDS / STEP) + 2; i++) level.updateRoomChange(STEP);
        assertTrue(level.roomRipple().ringCount() > 0 || level.roomRipple().motes().count() > 0, "the ripple plays where the hero appears");
        level.resetCurrentRoom(new com.jlogicsoftware.kimeria.entity.player.Player(harness.assets(), harness.game(), 0, 0));
        assertEquals(0, level.roomRipple().ringCount() + level.roomRipple().motes().count(), "a retry after death is instant (D3): no ripple, nothing left over");
        assertNull(level.activeRipple());
        assertTrue(!level.roomRipple().heroUnseen(), "the retried hero is drawn at once");
        assertEquals(0.20f, RoomRippleFx.LEAVE_HOLD_SECONDS, 0f);
    }
}
