package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.KimeriaGame;
import com.jlogicsoftware.kimeria.entity.Actor;
import com.jlogicsoftware.kimeria.entity.Entity;
import com.jlogicsoftware.kimeria.entity.WorldObject;
import com.jlogicsoftware.kimeria.entity.enemy.Enemy;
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
 * frame of the hero's and all the objects' positions from the room's edge, and of each monster's, escalator's and falling platform's state,
 * facing and velocity. The hash notices a difference in the middle of a run that ends alike. Positions are taken from the room's edge, but a room moved to x 0 still differs by rounding
 * (about 1.6 % of the frames), so after such a move only the end and the frame of a run can be compared (the report mode counts the rest).
 * <p>
 * Every Forest room is run {@link #RUNS} times, caves included: the first {@link #BLIND} runs are blind (the hero holds right and jumps at
 * random and dies as the game has it), the others are armed: the hero cannot be hurt, turns back now and then, swings the sword and shoots, so
 * monsters are killed by the blade, by fire and by a stomp, and their bodies are crumbled, burnt and passed. A cave is entered as the game enters it: the hero stands in the decoy portal
 * of its long room, {@code beginLeaving}, {@code enterNextRoom}. The harness begins each level as the game does (an empty pending inventory), so a record does not depend on the room that ran before. Seeds are keyed by room name alone (names are unique in the game), so they
 * do not move with the map a room stands in. The hash adds the objects up, so it does not depend on the order of the object list.
 * <p>
 * The record is {@code src/test/resources/baseline/<level>/traces.txt}; {@link RoomTracesTest} and the Gradle task {@code roomTraces} read and write it.
 */
final class RoomTraces {
    static final int BLIND = 100, ARMED = 20, RUNS = BLIND + ARMED;
    private static final long SEED = 0x6B1D_529AL;
    private static final int MAX_FRAMES = 25 * 60;
    private static final int DELAY_FRAMES = 120, JUMP_MIN = 25, JUMP_SPAN = 60, JUMP_HOLD_FRAMES = 14;
    /** The armed hero: how often he turns back (1 in so many frames) and for how long, swings, shoots, and when his fire is refilled. */
    private static final int TURN_ODDS = 150, TURN_FRAMES = 60, SWING_ODDS = 25, SHOOT_ODDS = 60, REFILL_FRAMES = 300, AMMO = 3;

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
    List<Room> rooms() { return rooms(KimeriaGame.levelNames()); }

    /** As {@link #rooms()} for the levels named. */
    List<Room> rooms(List<String> levels) {
        List<Room> rooms = new ArrayList<>();
        for (String map : levels) {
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

    /** The room as the game opens it for a first visit: a straight room by walking to it, a cave through its portal, a wolf den by falling through its pit. */
    Level open(Room room) {
        if (!room.cave()) return harness.room(room.map(), room.name());
        Level level = harness.room(room.map(), room.longRoom());
        enterSide(level, harness, level.roomLayout.decoyNamed(room.side()));
        if (!level.inSideRoom() || !room.name().equals(level.sideRoomName())) throw new AssertionError(room.name() + ": the portal did not lead to the cave");
        return level;
    }

    /**
     * The hero of {@code level} (a room that holds {@code decoy}) goes into its side room as the game takes him: through the portal, or, for a wolf den (#995), by falling
     * through its pit, landing on the plateau and set there as after a death, so that every run begins alike.
     */
    static void enterSide(Level level, HeadlessLevelHarness harness, RoomLayout.Decoy decoy) {
        enterSide(level, decoy, () -> new Player(harness.assets(), harness.game(), 0, 0));
    }

    /** {@link #enterSide(Level, HeadlessLevelHarness, RoomLayout.Decoy)} for a test that has no harness: {@code fresh} makes a hero as the game builds one. */
    static void enterSide(Level level, RoomLayout.Decoy decoy, java.util.function.Supplier<Player> fresh) {
        Rectangle portal = decoy.rect();
        if (decoy.den()) {
            level.player.position.set(portal.x + 24 - Player.BODY_OFFSET_X - Player.BODY_WIDTH / 2f, 320);
            level.player.velocity.set(0, 0);
            for (int i = 0; i < 600 && !level.denDropDue(); i++) level.update(HeadlessLevelHarness.STEP);
            if (!level.denDropDue()) throw new AssertionError("the hero did not fall into the den's pit");
            level.dropIntoDen(fresh.get());
            for (int i = 0; i < 120; i++) level.update(HeadlessLevelHarness.STEP);   // he lands on the plateau
            level.resetCurrentRoom(fresh.get());
        } else {
            level.player.position.set(portal.x + portal.width / 2 - Player.BODY_OFFSET_X - Player.BODY_WIDTH / 2f,
                portal.y + portal.height / 2 - Player.BODY_OFFSET_Y - Player.BODY_HEIGHT / 2f);
            level.beginLeaving();
            level.enterNextRoom(fresh.get());
        }
        level.roomRipple().clear();
    }

    /**
     * All {@link #RUNS} traces of a room on one level that is reset between runs, as {@code BlindRunnerTest} runs it, in the order of the record. The
     * armed runs go first: a cave opens its way back after 15 deaths in a row in the stay (#872), a portal at the left that only a hero who turns
     * back reaches, and the armed hero cannot die, so he must meet the cave as a fresh level has it. The blind runs, which only die or pass to the
     * right, are not changed by the armed ones before them.
     */
    List<Trace> record(Room room) {
        Level level = open(room);
        Trace[] traces = new Trace[RUNS];
        for (int i = 0; i < RUNS; i++) {
            int run = (i + BLIND) % RUNS;
            level.resetCurrentRoom(fresh());
            traces[run] = run(level, room.name(), run);
        }
        return List.of(traces);
    }

    /** The same run on a level built for it alone, never reset. */
    Trace recordFresh(Room room, int run) { return run(open(room), room.name(), run); }

    long seed(String room, int run) { return SEED + room.hashCode() * 1_000_003L + run; }

    private Player fresh() { return new Player(harness.assets(), harness.game(), 0, 0); }

    private Trace run(Level level, String key, int index) {
        Random random = new Random(seed(key, index));
        boolean armed = index >= BLIND;
        harness.invulnerable = armed;
        try { return run(level, random, armed); } finally { harness.invulnerable = false; harness.held.clear(); harness.pressed.clear(); }
    }

    private Trace run(Level level, Random random, boolean armed) {
        int turnLeft = 0;
        if (armed) level.rangedStock.restore(AMMO);
        int delay = random.nextInt(DELAY_FRAMES), k = JUMP_MIN + random.nextInt(JUMP_SPAN), jumpFramesLeft = 0;
        Player player = level.player;
        Rectangle room = level.ground.bounds(), flag = levelEnd(level, room);
        long hash = 0;
        for (int frame = 0; frame < MAX_FRAMES; frame++) {
            harness.held.clear(); harness.pressed.clear();
            if (frame >= delay) {
                harness.held.add(Input.Keys.D);
                if (jumpFramesLeft == 0 && player.isOnGround() && random.nextInt(k) == 0) jumpFramesLeft = JUMP_HOLD_FRAMES;
                if (jumpFramesLeft > 0) { harness.held.add(Input.Keys.J); jumpFramesLeft--; }
                if (player.canInteract()) harness.held.add(Input.Keys.W);
            }
            if (armed) {
                if (turnLeft == 0 && random.nextInt(TURN_ODDS) == 0) turnLeft = TURN_FRAMES;
                if (turnLeft > 0) { turnLeft--; harness.held.remove(Input.Keys.D); harness.held.add(Input.Keys.A); }
                if (random.nextInt(SWING_ODDS) == 0) { harness.held.add(Input.Keys.K); harness.pressed.add(Input.Keys.K); }
                if (random.nextInt(SHOOT_ODDS) == 0) { harness.held.add(Input.Keys.L); harness.pressed.add(Input.Keys.L); }
                if (frame % REFILL_FRAMES == REFILL_FRAMES - 1) level.rangedStock.restore(AMMO);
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

    /** One object's kind, place from the room's edge, facing and, for an actor, its state; for a monster also whether it is defeated and its velocity. */
    private static long entity(Entity e, Rectangle room) {
        long state = e.facingRight ? 1 : 2;
        if (e instanceof Actor<?> a && a.getState() != null) state += 31L * a.getState().name().hashCode();
        if (e instanceof Enemy<?> m) state = state * 31 + (m.isDefeated() ? 1 : 0) + Float.floatToIntBits(m.velocity.x) * 17L + Float.floatToIntBits(m.velocity.y) * 19L;
        return mix(mix(state) + mix(e.getClass().getSimpleName().hashCode())
            + mix(Float.floatToIntBits(e.position.x - room.x) * 0x9E3779B1L + Float.floatToIntBits(e.position.y - room.y)));
    }

    /** The hero's place and the sum of every live object's state (the escalators and falling platforms, which are lists of their own, too), all from the room's left and top edge. */
    private static long frameHash(Level level, Rectangle room) {
        long sum = 0;
        for (int i = 0; i < level.ground.escalators.size(); i++) sum += entity(level.ground.escalators.get(i), room);
        for (int i = 0; i < level.ground.fallingPlatforms.size(); i++) sum += entity(level.ground.fallingPlatforms.get(i), room);
        for (int i = 0; i < level.objects.size(); i++) {
            WorldObject o = level.objects.get(i);
            if (!(o instanceof Entity e) || e.isRemoved()) continue;
            sum += entity(e, room);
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
        for (TiledObject o : level.roomMaps().get(level.currentRoomIndex()).layer("SpawnPoints"))
            if ("Checkpoint".equals(o.type)) return new Rectangle(o.x, o.y, o.width, o.height);
        return null;
    }
}
