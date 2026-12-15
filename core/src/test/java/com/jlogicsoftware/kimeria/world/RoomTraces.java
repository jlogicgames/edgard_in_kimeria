package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.KimeriaGame;
import com.jlogicsoftware.kimeria.entity.Entity;
import com.jlogicsoftware.kimeria.entity.WorldObject;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.tiled.TiledObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * The trace of a seeded blind run (#977, D286): what a room does to a hero who holds right and jumps at random, kept exactly, so a change
 * that must not alter play (a refactor of {@code Level} or of the monsters) can be shown not to. One trace is the end of the run (passed,
 * died, timed out), the frame it ended on, the hero's last position from the room's left and top edge as float bits, and a hash over every
 * frame of the hero's and all the objects' positions from the room's edge. The hash notices a difference in the middle of a run that ends
 * alike. Everything is relative to the room, so the record holds whether or not the room lies at x 0 (a moved room only differs by rounding;
 * the report mode counts that).
 * <p>
 * Every Forest room is run {@link #RUNS} times, caves included. A cave is entered as the game enters it: the hero stands in the decoy portal
 * of its long room, {@code beginLeaving}, {@code enterNextRoom}. Each room opens on an empty inventory (the harness shares one between levels, and a
 * pickup left pending there by an earlier room would be missing from the next level that is built). Seeds are keyed by room name alone (names are unique in the game), so they
 * do not move with the map a room stands in. The hash adds the objects up, so it does not depend on the order of the object list.
 * <p>
 * The record is {@code src/test/resources/baseline/traces.txt}; {@link RoomTracesTest} and the Gradle task {@code roomTraces} read and write it.
 */
final class RoomTraces {
    static final int RUNS = 100;
    private static final long SEED = 0x6B1D_529AL;
    private static final int MAX_FRAMES = 25 * 60;
    private static final int DELAY_FRAMES = 120, JUMP_MIN = 25, JUMP_SPAN = 60, JUMP_HOLD_FRAMES = 14;

    /** A room to run: its map, its name, and for a cave the long room that holds its portal and the portal's name. */
    record Room(String map, String name, String longRoom, String side) {
        boolean cave() { return side != null; }
    }

    enum End { PASSED, DEAD, STUCK }

    /** One run: its end, the frame it ended on, the hero's position from the room's left and top edge as float bits, and the hash of the whole run. */
    record Trace(End end, int frame, int xBits, int yBits, long hash) {
        String line() { return String.format("%c %d %08x %08x %016x", end.name().charAt(0), frame, xBits, yBits, hash); }

        static Trace parse(String line) {
            String[] p = line.split(" ");
            End end = switch (p[0].charAt(0)) { case 'P' -> End.PASSED; case 'D' -> End.DEAD; default -> End.STUCK; };
            return new Trace(end, Integer.parseInt(p[1]), (int) Long.parseLong(p[2], 16), (int) Long.parseLong(p[3], 16), Long.parseUnsignedLong(p[4], 16));
        }

        float x() { return Float.intBitsToFloat(xBits); }
        float y() { return Float.intBitsToFloat(yBits); }
    }

    private final HeadlessLevelHarness harness;

    RoomTraces(HeadlessLevelHarness harness) { this.harness = harness; }

    /** Every room of every Forest level in play order, each level's caves after its straight rooms. */
    List<Room> rooms() {
        List<Room> rooms = new ArrayList<>();
        for (String map : KimeriaGame.levelNames()) {
            Level level = harness.roomOf(map, 0);
            RoomLayout layout = level.roomLayout;
            for (int i = 0; i < layout.rooms.size(); i++) {
                if (!layout.isSide(i)) { rooms.add(new Room(map, layout.rooms.get(i).id(), null, null)); continue; }
                RoomLayout.Decoy decoy = layout.decoyTo(i);
                rooms.add(new Room(map, layout.rooms.get(i).id(), layout.rooms.get(decoy.longRoom()).id(), decoy.side()));
            }
        }
        return rooms;
    }

    /** The room as the game opens it for a first visit: a straight room by walking to it, a cave through its portal. */
    Level open(Room room) {
        harness.game().artifacts().clear(); // the harness's inventory is shared by every level it builds: a pickup left pending by an earlier room would be missing here
        if (!room.cave()) return harness.room(room.map(), room.name());
        Level level = harness.room(room.map(), room.longRoom());
        Rectangle portal = level.roomLayout.decoyNamed(room.side()).rect();
        level.player.position.set(portal.x + portal.width / 2 - Player.BODY_OFFSET_X - Player.BODY_WIDTH / 2f,
            portal.y + portal.height / 2 - Player.BODY_OFFSET_Y - Player.BODY_HEIGHT / 2f);
        level.beginLeaving();
        level.enterNextRoom(fresh());
        level.roomRipple().clear();
        if (!level.inSideRoom() || !room.name().equals(level.sideRoomName())) throw new AssertionError(room.name() + ": the portal did not lead to the cave");
        return level;
    }

    /** All {@link #RUNS} traces of a room on one level that is reset between runs, as {@code BlindRunnerTest} runs it. */
    List<Trace> record(Room room) {
        Level level = open(room);
        List<Trace> traces = new ArrayList<>(RUNS);
        for (int run = 0; run < RUNS; run++) {
            level.resetCurrentRoom(fresh());
            traces.add(run(level, room.name(), run));
        }
        return traces;
    }

    /** The same run on a level built for it alone, never reset. */
    Trace recordFresh(Room room, int run) { return run(open(room), room.name(), run); }

    long seed(String room, int run) { return SEED + room.hashCode() * 1_000_003L + run; }

    private Player fresh() { return new Player(harness.assets(), harness.game(), 0, 0); }

    private Trace run(Level level, String key, int index) {
        Random random = new Random(seed(key, index));
        int delay = random.nextInt(DELAY_FRAMES), k = JUMP_MIN + random.nextInt(JUMP_SPAN), jumpFramesLeft = 0;
        Player player = level.player;
        Rectangle room = level.currentRoomBounds(), flag = levelEnd(level, room);
        long hash = 0;
        for (int frame = 0; frame < MAX_FRAMES; frame++) {
            harness.held.clear(); harness.pressed.clear();
            if (frame >= delay) {
                harness.held.add(Input.Keys.D);
                if (jumpFramesLeft == 0 && player.isOnGround() && random.nextInt(k) == 0) jumpFramesLeft = JUMP_HOLD_FRAMES;
                if (jumpFramesLeft > 0) { harness.held.add(Input.Keys.J); jumpFramesLeft--; }
                if (player.canInteract()) harness.held.add(Input.Keys.W);
            }
            level.update(HeadlessLevelHarness.STEP);
            hash = mix(hash + frameHash(level, room));
            if (player.isGotHit()) return trace(End.DEAD, frame + 1, player, room, hash);
            if (level.atRoomExit() || (flag != null && flag.overlaps(player.hitboxBounds()))) return trace(End.PASSED, frame + 1, player, room, hash);
        }
        return trace(End.STUCK, MAX_FRAMES, player, room, hash);
    }

    private static Trace trace(End end, int frame, Player player, Rectangle room, long hash) {
        return new Trace(end, frame, Float.floatToIntBits(player.position.x - room.x), Float.floatToIntBits(player.position.y - room.y), hash);
    }

    /** The hero's place and the sum of every live object's place and kind, all from the room's left and top edge. */
    private static long frameHash(Level level, Rectangle room) {
        long sum = 0;
        for (int i = 0; i < level.objects.size(); i++) {
            WorldObject o = level.objects.get(i);
            if (!(o instanceof Entity e) || e.isRemoved()) continue;
            sum += mix(mix(o.getClass().getSimpleName().hashCode()) + mix(Float.floatToIntBits(e.position.x - room.x) * 0x9E3779B1L + Float.floatToIntBits(e.position.y - room.y)));
        }
        Player p = level.player;
        return mix(mix(Float.floatToIntBits(p.position.x - room.x) * 0x9E3779B1L + Float.floatToIntBits(p.position.y - room.y)) + sum);
    }

    private static long mix(long v) {
        v += 0x9E3779B97F4A7C15L;
        v = (v ^ (v >>> 30)) * 0xBF58476D1CE4E5B9L;
        v = (v ^ (v >>> 27)) * 0x94D049BB133111EBL;
        return v ^ (v >>> 31);
    }

    /** The Checkpoint that ends the level when this room holds it: the last room has no exit to reach. */
    private static Rectangle levelEnd(Level level, Rectangle room) {
        for (TiledObject o : level.map.layer("SpawnPoints"))
            if ("Checkpoint".equals(o.type) && room.contains(o.x + o.width / 2, o.y + o.height / 2)) return new Rectangle(o.x, o.y, o.width, o.height);
        return null;
    }
}
