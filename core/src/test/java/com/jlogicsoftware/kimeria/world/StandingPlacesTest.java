package com.jlogicsoftware.kimeria.world;

import com.jlogicsoftware.kimeria.testsupport.BuiltLevels;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.jlogicsoftware.kimeria.KimeriaGame;
import com.jlogicsoftware.kimeria.effects.Shaders;
import com.jlogicsoftware.kimeria.effects.SoftDot;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.HeroBody;
import com.jlogicsoftware.kimeria.tiled.TiledObject;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Every place of every shipped room where the game puts the hero or he has to stand (#1010): the return point of {@code forest-verge-den} lay inside the
 * right wall of {@code forest-verge}, and the wall pushed him up over the view. A start ({@code RoomStart}, {@code DecoyStart}) holds his body inside the
 * room, in no solid and no door, his feet on the top of a block or a one-way platform; in a door (an exit, the level's end, a return portal) he can stand
 * on some floor. {@code check_standing_places} of {@code tools/check_tiled_links.py} reads the same rule off the maps.
 */
class StandingPlacesTest {
    private static final float STEP = HeadlessLevelHarness.STEP;
    private final HeadlessLevelHarness h = new HeadlessLevelHarness();

    @BeforeEach void setUp() { h.setUp(); }
    @AfterEach void tearDown() { Shaders.dispose(); SoftDot.dispose(); h.restoreGlobals(); }

    private Player fresh() { return new Player(h.assets(), h.game(), 0, 0); }

    private static Rectangle bodyAt(Vector2 start) { return new Rectangle(start.x + HeroBody.LEFT, start.y + HeroBody.TOP, HeroBody.W, HeroBody.H); }

    private static boolean besideX(Rectangle a, Rectangle b) { return a.x < b.x + b.width && b.x < a.x + a.width; }

    /** One room's floors and solids: blocks, one-way platforms (floors only) and the walls a lever moves, where they stand at the start. */
    private record Ground(Rectangle room, List<Rectangle> solids, List<Rectangle> floors) {
        static Ground of(RoomMap own) {
            List<Rectangle> solids = new ArrayList<>(), floors = new ArrayList<>();
            for (TiledObject c : own.layer(RoomMap.COLLISIONS)) {
                if ("QuickSand".equals(c.type)) continue;
                floors.add(RoomLayout.rect(c));
                if (!"Platform".equals(c.type)) solids.add(RoomLayout.rect(c));
            }
            for (TiledObject o : own.layer(RoomMap.SPAWN_POINTS))
                if ("Actionable".equals(o.type) && "Wall".equals(o.prop("type", ""))) solids.add(RoomLayout.rect(o));
            return new Ground(own.room.bounds(), solids, floors);
        }

        boolean free(Rectangle body) { return room.contains(body) && solids.stream().noneMatch(body::overlaps); }

        String problem(Rectangle body, List<Rectangle> doors) {
            if (!room.contains(body)) return "leaves the room " + room;
            for (Rectangle s : solids) if (body.overlaps(s)) return "stands in the solid " + s;
            if (floors.stream().noneMatch(f -> Math.abs(f.y - (body.y + body.height)) < .5f && besideX(f, body))) return "has no floor under its feet";
            for (Rectangle d : doors) if (body.overlaps(d)) return "stands in the door " + d + ": he would leave at once";
            return null;
        }

        /** Some place on a floor has the hero's body in the door. */
        boolean canStandIn(Rectangle door) {
            if (!room.contains(door)) return false;
            for (Rectangle f : floors) for (float x = door.x - HeroBody.W + 1; x < door.x + door.width; x++) {
                Rectangle body = new Rectangle(x, f.y - HeroBody.H, HeroBody.W, HeroBody.H);
                if (besideX(f, body) && body.overlaps(door) && free(body)) return true;
            }
            return false;
        }
    }

    @Test void everyStartAndEveryDoorOfEveryRoomIsAPlaceToStand() {
        List<String> wrong = new ArrayList<>();
        int rooms = 0, starts = 0, doors = 0;
        for (String map : BuiltLevels.names()) {
            for (RoomMap own : h.roomOf(map, 0).roomMaps()) {
                rooms++;
                Ground ground = Ground.of(own);
                String at = map + "/" + own.room.id() + ": ";
                List<Rectangle> ways = new ArrayList<>();
                if (own.room.exit() != null) ways.add(own.room.exit());
                if (own.decoyTo != null) ways.add(own.decoyTo.back());
                for (TiledObject o : own.layer(RoomMap.SPAWN_POINTS)) if ("Checkpoint".equals(o.type)) ways.add(RoomLayout.rect(o)); // the level's end too
                for (Rectangle way : ways) { doors++; if (!ground.canStandIn(way)) wrong.add(at + "no floor lets the hero stand in the door " + way); }
                if (own.decoy != null) ways.add(own.decoy.rect());
                starts++;
                String entrance = ground.problem(bodyAt(own.room.entrance()), ways);
                if (entrance != null) wrong.add(at + "the hero at its entrance " + own.room.entrance() + " " + entrance);
                if (own.decoy == null) continue;
                starts++;
                String back = ground.problem(bodyAt(own.decoy.start()), ways);
                if (back != null) wrong.add(at + "the hero back from " + own.decoy.side() + " " + own.decoy.start() + " " + back);
            }
        }
        assertTrue(wrong.isEmpty(), String.join("\n", wrong));
        assertTrue(rooms >= 81 && starts >= 95 && doors >= 94, rooms + " rooms, " + starts + " starts, " + doors + " doors: none may be skipped");
    }

    /** The real level, with its monsters and traps: put there, he stays where the map says, unhurt and in no door, for a second without a key. */
    private void standsStill(Level level, Vector2 start, String where) {
        assertEquals(start, level.player.position, where);
        Rectangle room = level.ground.bounds();
        for (int f = 0; f < 60; f++) {
            level.update(STEP);
            assertFalse(level.player.isGotHit(), where + ": hit in frame " + f);
            assertFalse(level.atDoor(), where + ": in a door in frame " + f);
            assertEquals(start.x, level.player.position.x, .01f, where + ": x in frame " + f);
            assertEquals(start.y, level.player.position.y, .01f, where + ": y in frame " + f);
            assertTrue(room.contains(level.player.hitboxBounds()), where + ": outside the room in frame " + f);
        }
    }

    @Test void theHeroStaysWhereEveryRoomPutsHim() {
        for (String map : BuiltLevels.names()) {
            Level level = h.roomOf(map, 0);
            for (int i = 0; ; i++) {
                RoomLayout.Room room = level.roomLayout.rooms.get(i);
                level.roomRipple().clear();
                standsStill(level, room.entrance(), map + "/" + room.id() + " entrance");
                if (!level.hasNextRoom()) break;
                level.enterNextRoom(fresh());
            }
        }
    }

    /**
     * A lift and a falling platform are no floor for a start: the first visit finds them in place, but a return (from a cave, or to gather for the elixir) rebuilds the room as
     * the hero left it ({@link RoomMemory#restoreObjects}), and then nothing is under his feet.
     */
    @Test void aLiftOrAFallingPlatformIsNoPlaceToStart() {
        for (String map : List.of("start-on-lift", "start-on-belt", "start-on-log")) {
            Level level = h.roomOf(map, 0);
            RoomMap own = level.roomMaps().get(0);
            assertEquals("has no floor under its feet", Ground.of(own).problem(bodyAt(own.room.entrance()), List.of()), map);
            for (int f = 0; f < 30; f++) {
                level.update(STEP);
                assertTrue(level.player.isOnGround(), map + ": the first visit, in the air in frame " + f);
            }
            if (map.equals("start-on-lift")) level.ground.escalators.get(0).performAction();
            for (int f = 0; f < 90; f++) level.update(STEP);
            level.memory.secure(level.player);
            level.resetCurrentRoom(fresh());
            level.update(STEP);
            level.update(STEP);
            assertFalse(level.player.isOnGround(), map + ": nothing is under him when he is back");
        }
    }

    /** Both ways a hero comes to a cave's return point (D205), and a step to either side of it: half a second of walking hurts nobody. */
    @Test void theHeroStaysWhereEveryCavePutsHimBackAndCanStepEitherWay() {
        int caves = 0;
        for (String map : BuiltLevels.names()) {
            for (RoomLayout.Decoy decoy : h.roomOf(map, 0).roomLayout.decoys) {
                caves++;
                String where = map + "/" + decoy.side();
                Level level = h.room(map, h.roomOf(map, 0).roomLayout.rooms.get(decoy.longRoom()).id());
                if (decoy.den()) RoomTraces.enterSide(level, h, decoy); // a wolf den (#995): the hero falls in through its pit and stands on its plateau
                else {
                    level.player.position.set(decoy.rect().x + decoy.rect().width / 2 - HeroBody.CENTRE, decoy.rect().y + decoy.rect().height - HeroBody.FEET);
                    level.beginLeaving();
                    assertTrue(level.decoyLeaving(), where);
                    level.enterNextRoom(fresh());
                    level.roomRipple().clear();
                }
                assertEquals(decoy.side(), level.currentRoomName());
                standsStill(level, level.roomLayout.rooms.get(decoy.sideRoom()).entrance(), where + " entrance");
                level.enterNextRoom(fresh());
                level.roomRipple().clear();
                standsStill(level, decoy.start(), where + " way back");
                for (int key : new int[]{Input.Keys.A, Input.Keys.D}) {
                    Level continued = h.roomOf(map, 0);
                    assertTrue(continued.startAtDecoy(decoy.side(), fresh()), where);
                    continued.roomRipple().clear();
                    standsStill(continued, decoy.start(), where + " on Continue");
                    h.held.add(key);
                    for (int f = 0; f < 30; f++) {
                        continued.update(STEP);
                        assertFalse(continued.player.isGotHit(), where + ": a step " + Input.Keys.toString(key) + " kills");
                        assertTrue(continued.ground.bounds().contains(continued.player.hitboxBounds()), where + ": a step " + Input.Keys.toString(key) + " leaves the room");
                    }
                    h.held.clear();
                    assertNotEquals(decoy.start().x, continued.player.position.x, 1f, where + ": he can walk " + Input.Keys.toString(key));
                }
            }
        }
        assertEquals(20, caves, "seventeen caves, the two wolf dens (#995) and the Swamp's first lodge (#1267)");
    }
}
