package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * #215, D38: a room without a ceiling let the hero climb a side wall and leave over the top. Walls can no
 * longer be grabbed (D121), but every room of every level must still keep the hero inside, however long he keeps
 * jumping against a side wall (the ceiling is now a guard, not the answer to a climb).
 */
class RoomCeilingTest {
    private static final float STEP = 1f / 60f;

    private final HeadlessLevelHarness harness = new HeadlessLevelHarness();
    private final Set<Integer> held = harness.held, pressed = harness.pressed;

    @BeforeEach void setUp() { harness.setUp(); }
    @AfterEach void restoreGlobals() { harness.restoreGlobals(); }

    private void frame(Level level) {
        level.update(STEP);
        pressed.clear();
    }

    private Level roomOf(String name, int index) { return harness.roomOf(name, index); }

    /** Stands the hero on the floor against one side wall, holds into it and jumps as often as the game allows. */
    private float highestPointReached(Level level, boolean leftWall, int frames) {
        return highestPointReached(level, leftWall, frames, groundLift(level, leftWall));
    }

    /** How far above the entrance's height the hero must stand to be out of the solid blocks at that wall (a bank, a mound or a ledge). */
    private float groundLift(Level level, boolean leftWall) {
        Rectangle room = level.ground.bounds(), body = new Rectangle(level.player.hitboxBounds());
        float y = body.y;
        body.x = leftWall ? room.x + 16 + 1 : room.x + room.width - 16 - 1 - body.width;
        for (boolean moved = true; moved; ) {
            moved = false;
            for (var b : level.ground.collisionBlocks) if (!b.isPlatform() && body.x < b.getX() + b.getWidth() && body.x + body.width > b.getX() && body.y < b.getY() + b.getHeight() && body.y + body.height > b.getY() + .5f) {
                body.y = b.getY() - body.height;
                moved = true;
            }
        }
        return y - body.y;
    }

    /** {@code lift} stands the hero that many px higher, e.g. on a ledge instead of the floor. */
    private float highestPointReached(Level level, boolean leftWall, int frames, float lift) {
        Rectangle room = level.ground.bounds();
        Player p = level.player;
        Rectangle b = p.hitboxBounds();
        float dx = leftWall ? room.x + 16 + 1 - b.x : room.x + room.width - 16 - 1 - (b.x + b.width);
        p.position.x += dx;
        p.position.y -= lift;
        float top = Float.MAX_VALUE;
        for (int i = 0; i < frames; i++) {
            held.clear();
            held.add(leftWall ? Input.Keys.A : Input.Keys.D);
            if (i % 2 == 0) { held.add(Input.Keys.J); pressed.add(Input.Keys.J); }
            frame(level);
            Rectangle hb = p.hitboxBounds();
            top = Math.min(top, hb.y);
            assertTrue(hb.x >= room.x - 1 && hb.x + hb.width <= room.x + room.width + 1,
                level.currentRoomName() + (leftWall ? " left" : " right") + ": left the room sideways at frame " + i + " " + hb);
            assertTrue(hb.y >= room.y - 1, level.currentRoomName() + (leftWall ? " left" : " right")
                + ": climbed out over the top at frame " + i + " " + hb + " room " + room);
        }
        held.clear();
        return top;
    }

    private int roomCount(String map) {
        Level level = roomOf(map, 0);
        int rooms = 1;
        for (; level.hasNextRoom(); rooms++) level.enterNextRoom(new Player(harness.assets(), harness.game(), 0, 0));
        return rooms;
    }

    private void assertCannotLeave(String map, int rooms) {
        for (int room = 0; room < rooms; room++) {
            for (boolean left : new boolean[]{true, false}) {
                // The lever lesson room (#418) differs from the route room: its exit ledge is 192 x 112 px of solid block against the right wall, so this sweep, which puts the hero on the floor
                // there, places him inside it and collision resolution ejects him through the floor. Real play cannot reach that state; the dedicated ledge test below covers the real wall.
                // That wall is swept from the ledge's top by theLeverLessonRoomLedgeDoesNotLetTheHeroOverTheTop.
                if (map.equals("forest-1") && room == 4 && !left) continue;
                // The hive room (#365) has the same kind of exit ledge (240 x 112 px of solid block against its right wall): its
                // wall is swept from the ledge's top by theHiveRoomLedgeDoesNotLetTheHeroOverTheTop.
                if (map.equals("forest-1") && room == 10 && !left) continue;
                // The fissure room (#366) too: its exit ledge is 224 x 96 px of solid block against its right wall, swept from
                // the ledge's top by theFissureRoomLedgeDoesNotLetTheHeroOverTheTop.
                if (map.equals("forest-2") && room == 2 && !left) continue;
                Level level = roomOf(map, room);
                if (!level.currentRoomName().equals("forest-boss")) highestPointReached(level, left, 60 * 20);
            }
        }
    }

    @Test void forest0RoomsKeepTheHeroInsideWhateverWallHeJumpsAgainst() { assertCannotLeave("forest-0", 6); }
    @Test void forest1KeepsTheHeroInside() { assertCannotLeave("forest-1", 12); }

    /** The route room's exit ledge (top y 144, against the right wall) is a 176 px head start up that wall. */
    @Test void theRouteRoomLedgeDoesNotLetTheHeroOverTheTop() {
        highestPointReached(roomOf("forest-1", 8), false, 60 * 20, 176);
    }

    /** The lever lesson room's exit ledge (top y 208, against the right wall, #418) is a 112 px head start up that wall. */
    @Test void theLeverLessonRoomLedgeDoesNotLetTheHeroOverTheTop() {
        highestPointReached(roomOf("forest-1", 4), false, 60 * 20, 112);
    }
    /** The hive room's exit ledge (top y 208, against the right wall, #365) is a 112 px head start up that wall. */
    @Test void theHiveRoomLedgeDoesNotLetTheHeroOverTheTop() {
        highestPointReached(roomOf("forest-1", 10), false, 60 * 20, 112);
    }

    @Test void forest2KeepsTheHeroInside() { assertCannotLeave("forest-2", 14); }
    /** Every room but the boss room, which is enclosed by plain blocks and has no side walls to stand against. */
    @Test void forest3KeepsTheHeroInside() { assertCannotLeave("forest-3", roomCount("forest-3")); }

    /** The fissure room's exit ledge (top y 224, against the right wall, #366) is a 96 px head start up that wall. */
    @Test void theFissureRoomLedgeDoesNotLetTheHeroOverTheTop() {
        highestPointReached(roomOf("forest-2", 2), false, 60 * 20, 96);
    }

    @Test void everyRoomIsClosedFromAboveByASlabEndingAtItsTopEdge() {
        for (String map : new String[]{"forest-0", "forest-1", "forest-2", "forest-3"}) {
            for (int index = 0; index < roomCount(map); index++) {
                Level level = roomOf(map, index);
                Rectangle room = level.ground.bounds();
                String where = map + " room " + index;
                var slab = level.ground.collisionBlocks.stream().filter(b -> b.getY() + b.getHeight() == room.y).findFirst().orElseThrow();
                assertEquals(room.x, slab.getX(), 0.01f, where);
                assertEquals(room.width, slab.getWidth(), 0.01f, where);
                assertTrue(slab.getHeight() >= 32, where + ": thick enough that no frame of jump travel tunnels through");
                assertFalse(slab.isPlatform() || slab.isWall() || slab.isQuickSand(), where);
            }
        }
    }

    /** The ladder room's exit ledge (y 208, against the right wall) is a 112 px head start up that wall. */
    @Test void theLadderRoomLedgeDoesNotLetTheHeroOverTheTop() {
        highestPointReached(roomOf("forest-0", 1), false, 60 * 20, 112);
    }

    /** Same for the platform room's exit ledge, which sits against the right wall. */
    @Test void thePlatformRoomLedgeDoesNotLetTheHeroOverTheTop() {
        highestPointReached(roomOf("forest-0", 3), false, 60 * 20, 112);
    }

    private static final float PLATFORM_STONE_OFFSET = 112;

    /** D48, #792: the platform room's falling stone starts where its lip hangs (y 128, under the soil block), inside the room and below the D38 slab. */
    @Test void theFallingStoneOfThePlatformRoomStartsInsideTheRoomUnderTheSlab() {
        Level level = roomOf("forest-0", 3);
        Rectangle room = level.ground.bounds();
        var stone = level.objects.stream().filter(com.jlogicsoftware.kimeria.entity.objects.FallingStone.class::isInstance)
            .map(com.jlogicsoftware.kimeria.entity.objects.FallingStone.class::cast).findFirst().orElseThrow();
        assertEquals(room.y + PLATFORM_STONE_OFFSET, stone.bodyBounds().y, 0.01f, "at its lip's top, 112 px under the room top (#792, raised a tile)");
        assertEquals(stone.lipBounds().y, stone.bodyBounds().y, 0.01f, "the stone leaves from where its lip is drawn (#792)");
        assertTrue(level.ground.collisionBlocks.stream().anyMatch(b -> b.getY() + b.getHeight() == room.y
            && b.getX() <= stone.bodyBounds().x && b.getX() + b.getWidth() >= stone.bodyBounds().x + stone.bodyBounds().width), "the slab lies over it");
        assertTrue(stone.bodyBounds().x >= room.x && stone.bodyBounds().x + stone.bodyBounds().width <= room.x + room.width);
    }

    /**
     * #360 (D71): the stone's lip must be on screen while the hero stands on the floor. Rooms are 8 px taller than the view and the
     * camera then shows the bottom of the room: forest-0 hangs it at y 112, under a soil block under the canopy (#550; raised a tile, 2026-12-05), forest-canopy hangs it under the dirt block over
     * the stone with its lip at y 40 (48 before #947) and forest-gate at y 24, forest-roost (#330, D146) under a deeper one at 92 (4 px up in its fringe, #947: the roots of the stone that strikes ahead read against it there), where no cloud lies behind it. Checked against the hero's own camera target,
     * standing on the floor, in every room with a stone here.
     */
    @Test void theStoneLipIsInsideTheCameraViewWhileTheHeroStandsOnTheFloor() {
        String[][] rooms = {{"forest-0", "3", "112"}, {"forest-2", "4", "92"}, {"forest-2", "11", "24"}, {"forest-2", "8", "40"}, {"forest-2", "3", "100"}, {"forest-2", "7", "130"}, {"forest-2", "13", "100"}};
        for (String[] r : rooms) {
            Level level = roomOf(r[0], Integer.parseInt(r[1]));
            var stone = level.objects.stream().filter(com.jlogicsoftware.kimeria.entity.objects.FallingStone.class::isInstance)
                .map(com.jlogicsoftware.kimeria.entity.objects.FallingStone.class::cast).findFirst().orElseThrow();
            Player p = level.player;
            p.position.x = stone.getX() - 200;  // on the floor before the stone's zone, the stone in view
            for (int i = 0; i < 60; i++) frame(level);
            assertTrue(p.isOnGround(), r[0] + ": the hero stands on the floor");
            var camera = p.roomCameraTarget();
            Rectangle view = new Rectangle(camera.x, camera.y, harness.game().logicalResolution().x, harness.game().logicalResolution().y);
            Rectangle lip = stone.lipBounds();
            String where = r[0] + " lip " + lip + " view " + view;
            assertEquals(Float.parseFloat(r[2]), lip.y, 0.01f, where + ": the lip's top");
            assertEquals(lip.y, stone.bodyBounds().y, 0.01f, where + ": the stone starts at its lip's top (#792)");
            assertTrue(lip.y >= view.y && lip.y + lip.height <= view.y + view.height, where + ": vertically on screen");
            assertTrue(lip.x >= view.x && lip.x + lip.width <= view.x + view.width, where + ": horizontally on screen");
            assertEquals(com.jlogicsoftware.kimeria.entity.objects.FallingStone.LIP_LOOSE, stone.lipFrame(), where);
        }
    }
}
