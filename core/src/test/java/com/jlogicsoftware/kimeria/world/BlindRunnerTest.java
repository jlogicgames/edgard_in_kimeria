package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.KimeriaGame;
import com.jlogicsoftware.kimeria.entity.items.Collectable;
import com.jlogicsoftware.kimeria.entity.items.ItemType;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.tiled.TiledObject;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.function.Executable;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.*;

/**
 * A player who runs blind (holds right and jumps at random, never swings a sword, never throws a fireball) must rarely get through a
 * room: a room a blind runner passes asks nothing of the player. Every linear room of every level in
 * {@link KimeriaGame#levelNames()} is run {@link #RUNS} times by a seeded runner; the number that reach the exit (in a last room, the flag that ends the level) within
 * {@link #LIMIT_SECONDS} of game time ("passes of 100") must stay within the level's limit.
 * <p>
 * Exempt: the tutorial {@value #TUTORIAL} (it teaches, so being passable is its job) and a room that holds a {@code Boss} (no exit to run to).
 * A room with nothing lethal is not exempt: a blind runner that passes it is exactly what this check must catch, and a room it cannot
 * pass costs nothing to keep.
 * <p>
 * The limits in {@link #LIMITS} were approved by the author (D219). {@link #RATCHET} lists the rooms
 * over their limit today with the passes measured; it may only go down (see {@link #verdict}). The report for the room designer, with where
 * the runs die and where the stuck ones end, goes to {@code build/reports/blind-runner.txt} of the module.
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class BlindRunnerTest {
    private static final String TUTORIAL = "forest-0";
    private static final int RUNS = 100;
    private static final long SEED = 0x6B1D_529AL;
    private static final float LIMIT_SECONDS = 25f;
    private static final int MAX_FRAMES = (int) (LIMIT_SECONDS * 60f);
    private static final int DELAY_FRAMES = 120, JUMP_MIN = 25, JUMP_SPAN = 60, JUMP_HOLD_FRAMES = 14;
    private static final int COLUMN_PX = 32, TOP_DEATH_COLUMNS = 5, TOP_STUCK_COLUMNS = 3;
    private static final String REPORT_FILE = "build/reports/blind-runner.txt";
    private static final String REASON = "moved unchanged from forest-2, so held to forest-3's limit with another seed (the seed is made from the map's and the room's names, D243); not reworked yet: its rework is planned in docs/FOREST_PLAN.md";
    /** Object types that cannot hurt the hero or are not objects of the room's play: everything else counts as a threat in the report. */
    private static final Set<String> HARMLESS = Set.of("Decor", "Wall", "Platform", "Room", "RoomStart", "RoomExit", "Hint", "Collectable",
        "FallingPlatform", "Trigger", "Torch", "Stone", "Escalator", "Ladder", "FireballRefill", "Player", "Deadline", "Checkpoint",
        "Actionable", "SideRoom", "ReturnPortal", "DecoyStart", "DecoyPortal", "BossLift", "HoneyFungus", "HangingVine");

    /** Passes of {@value #RUNS} allowed per level (D219, D228); a level absent here fails the test. */
    private static final Map<String, Integer> LIMITS = Map.of("forest-1", 20, "forest-2", 5, "forest-3", 1, "forest-4", 0);
    /** Rooms over their limit today ("map/room" to passes measured, REASON). A ratchet only goes down; slack would hide a later rise. */
    private record Row(int passes, String reason) { }
    private static final Map<String, Row> RATCHET = Map.ofEntries(
        Map.entry("forest-3/forest-glade", new Row(12, REASON)), Map.entry("forest-3/forest-ridge", new Row(4, REASON)));

    private enum End { PASSED, DEAD, STUCK }

    private record Spot(float x, String threat, boolean pit) { }

    private static final class RoomResult {
        final String key;
        int passes, deaths, stuck, threats, coins;
        final Map<Integer, Integer> deathColumns = new TreeMap<>(), stuckColumns = new TreeMap<>();
        final Map<Integer, Map<String, Integer>> columnThreats = new TreeMap<>();
        RoomResult(String key) { this.key = key; }
    }

    private final HeadlessLevelHarness harness = new HeadlessLevelHarness();
    private List<RoomResult> sweepResults;

    @BeforeAll void setUp() { harness.setUp(); }
    @AfterAll void tearDown() { harness.restoreGlobals(); }

    /** The ratchet rule: null when {@code passes} is acceptable, else what to do. {@code recorded} is null for a room with no row. */
    static String verdict(String key, int passes, int limit, Integer recorded) {
        if (recorded == null) return passes > limit ? key + " passes " + passes + " of " + RUNS + " blind, over its limit " + limit + ": rework the room or record it in RATCHET" : null;
        if (passes > recorded) return key + " rose to " + passes + ", above its ratchet " + recorded;
        if (passes <= limit) return key + " is at " + passes + ", within its limit " + limit + ": remove the row";
        if (passes < recorded) return key + " fell to " + passes + ": lower the ratchet to " + passes;
        return null;
    }

    private static Integer ratchetOf(String key) { Row row = RATCHET.get(key); return row == null ? null : row.passes(); }

    @Test void blindRunnerRarelyPassesARoom() throws IOException {
        List<RoomResult> results = sweep();
        writeReport(results);
        List<Executable> checks = new ArrayList<>();
        for (RoomResult r : results) {
            String map = r.key.substring(0, r.key.indexOf('/'));
            Integer limit = LIMITS.get(map);
            if (limit == null) { checks.add(() -> fail("level " + map + " has no blind-runner limit in LIMITS: add one\n" + roomReport(r))); continue; }
            String why = verdict(r.key, r.passes, limit, ratchetOf(r.key));
            if (why != null) checks.add(() -> fail(why + "\n" + roomReport(r)));
        }
        for (String key : RATCHET.keySet())
            if (results.stream().noneMatch(r -> r.key.equals(key))) checks.add(() -> fail("RATCHET row " + key + " names no room that is run"));
        assertAll(checks);
    }

    /** The canopy's coin lies at the end of a climb (#947): no run of the hundred takes it by chance. */
    @Test void theBlindRunnerNeverTakesTheCanopysCoin() {
        RoomResult canopy = sweep().stream().filter(r -> r.key.equals("forest-2/forest-canopy")).findFirst().orElseThrow();
        assertEquals(0, canopy.coins);
    }

    @Test void theRatchetRuleOnlyGoesDown() {
        assertNotNull(verdict("m/r", 60, 20, null), "no row and over the limit fails");
        assertNull(verdict("m/r", 20, 20, null), "no row and at the limit passes");
        assertNull(verdict("m/r", 60, 20, 60), "equal to the row passes");
        assertTrue(verdict("m/r", 61, 20, 60).contains("rose"), "above the row fails");
        assertTrue(verdict("m/r", 50, 20, 60).contains("lower the ratchet to 50"), "below the row asks to lower it");
        assertTrue(verdict("m/r", 20, 20, 60).contains("remove the row"), "at the limit with a row asks to remove it");
        assertTrue(verdict("m/r", 3, 20, 60).contains("remove the row"), "under the limit with a row asks to remove it");
    }

    @Test void aReusedLevelGivesTheRunsOfAFreshBuild() {
        for (String room : new String[]{"forest-1-mob", "forest-1-traps", "forest-roost"}) {
            String map = room.equals("forest-roost") ? "forest-2" : "forest-1";
            Level reused = harness.room(map, room);
            int index = linearIndex(reused);
            for (int run = 0; run < 12; run++) {
                reused.resetCurrentRoom(new Player(harness.assets(), harness.game(), 0, 0));
                End a = run(reused, map + "/" + room, run, new ArrayList<>());
                End b = run(harness.room(map, room), map + "/" + room, run, new ArrayList<>());
                assertEquals(b, a, room + " run " + run + " (room " + index + "): reuse differs from a fresh build");
            }
        }
    }

    private static int linearIndex(Level level) { return level.currentRoomNumber() - 1; }

    private List<RoomResult> sweep() {
        if (sweepResults != null) return sweepResults;
        List<RoomResult> results = new ArrayList<>();
        for (String map : KimeriaGame.levelNames()) {
            if (map.equals(TUTORIAL)) continue;
            Level level = harness.roomOf(map, 0);
            for (int room = 0; room < level.roomLayout.linearCount; room++) {
                if (room > 0) level.enterNextRoom(new Player(harness.assets(), harness.game(), 0, 0));
                if (holdsBoss(level, room)) continue;
                String key = map + "/" + level.currentRoomName();
                RoomResult r = new RoomResult(key);
                r.threats = threatsOf(level, room).size();
                for (int run = 0; run < RUNS; run++) {
                    level.resetCurrentRoom(new Player(harness.assets(), harness.game(), 0, 0));
                    List<Spot> where = new ArrayList<>();
                    var coin = level.objects.stream().filter(o -> o instanceof Collectable c && c.type() == ItemType.COIN).map(Collectable.class::cast).findFirst().orElse(null);
                    End end = run(level, key, run, where);
                    if (coin != null && coin.isCollected()) r.coins++;
                    switch (end) {
                        case PASSED -> r.passes++;
                        case DEAD -> { r.deaths++; tally(r, r.deathColumns, where.get(0), true); }
                        case STUCK -> { r.stuck++; tally(r, r.stuckColumns, where.get(0), false); }
                    }
                }
                results.add(r);
            }
        }
        return sweepResults = results;
    }

    private static void tally(RoomResult r, Map<Integer, Integer> columns, Spot spot, boolean death) {
        int column = Math.max(0, (int) (spot.x / COLUMN_PX));
        columns.merge(column, 1, Integer::sum);
        if (death) r.columnThreats.computeIfAbsent(column, c -> new TreeMap<>()).merge(spot.threat, 1, Integer::sum);
    }

    private static boolean holdsBoss(Level level, int room) {
        for (TiledObject o : level.map.layer("SpawnPoints")) if ("Boss".equals(o.type) && level.roomLayout.owner(o) == room) return true;
        return false;
    }

    private static List<TiledObject> threatsOf(Level level, int room) {
        List<TiledObject> threats = new ArrayList<>();
        for (TiledObject o : level.map.layer("SpawnPoints"))
            if (!HARMLESS.contains(o.type) && level.roomLayout.owner(o) == room) threats.add(o);
        return threats;
    }

    /** One seeded blind run of the room the level stands in; {@code where} gets the end spot (room-relative x, nearest threat). */
    private End run(Level level, String key, int index, List<Spot> where) {
        Random random = new Random(SEED + key.hashCode() * 1_000_003L + index);
        int delay = random.nextInt(DELAY_FRAMES), k = JUMP_MIN + random.nextInt(JUMP_SPAN), jumpFramesLeft = 0;
        Player player = level.player;
        Rectangle flag = levelEnd(level);
        for (int frame = 0; frame < MAX_FRAMES; frame++) {
            harness.held.clear(); harness.pressed.clear();
            if (frame >= delay) {
                harness.held.add(Input.Keys.D);
                if (jumpFramesLeft == 0 && player.isOnGround() && random.nextInt(k) == 0) jumpFramesLeft = JUMP_HOLD_FRAMES;
                if (jumpFramesLeft > 0) { harness.held.add(Input.Keys.J); jumpFramesLeft--; }
                if (player.canInteract()) harness.held.add(Input.Keys.W);
            }
            level.update(HeadlessLevelHarness.STEP);
            if (player.isGotHit()) { where.add(spot(level)); return End.DEAD; }
            if (level.atRoomExit() || (flag != null && flag.overlaps(player.hitboxBounds()))) return End.PASSED;
        }
        where.add(spot(level));
        return End.STUCK;
    }

    /** The Checkpoint that ends the level when this room holds it: the last room has no exit to reach. */
    private static Rectangle levelEnd(Level level) {
        for (TiledObject o : level.map.layer("SpawnPoints"))
            if ("Checkpoint".equals(o.type) && level.roomLayout.owner(o) == level.currentRoomNumber() - 1) return new Rectangle(o.x, o.y, o.width, o.height);
        return null;
    }

    private static Spot spot(Level level) {
        Rectangle room = level.currentRoomBounds(), body = level.player.hitboxBounds();
        float cx = body.x + body.width / 2, cy = body.y + body.height / 2;
        boolean pit = level.touchesDeadline(body);
        String near = "none";
        float best = Float.MAX_VALUE;
        for (TiledObject o : threatsOf(level, level.currentRoomNumber() - 1)) {
            float dx = o.x + o.width / 2 - cx, dy = o.y + o.height / 2 - cy, d = dx * dx + dy * dy;
            if (d < best) { best = d; near = o.type + "#" + o.id + (o.name.isEmpty() ? "" : " " + o.name); }
        }
        return new Spot(cx - room.x, pit ? "pit" : near, pit);
    }

    private static String roomReport(RoomResult r) {
        StringBuilder s = new StringBuilder(String.format(Locale.ROOT, "%s: passes %d, deaths %d, stuck %d (threat objects in the room: %d)%n",
            r.key, r.passes, r.deaths, r.stuck, r.threats));
        top(s, "  deaths at", r.deathColumns, r.columnThreats, TOP_DEATH_COLUMNS);
        top(s, "  stuck at", r.stuckColumns, null, TOP_STUCK_COLUMNS);
        return s.toString();
    }

    private static void top(StringBuilder s, String label, Map<Integer, Integer> columns, Map<Integer, Map<String, Integer>> threats, int n) {
        List<Map.Entry<Integer, Integer>> sorted = new ArrayList<>(columns.entrySet());
        sorted.sort((a, b) -> b.getValue() != a.getValue().intValue() ? b.getValue() - a.getValue() : a.getKey() - b.getKey());
        for (int i = 0; i < Math.min(n, sorted.size()); i++) {
            int column = sorted.get(i).getKey();
            s.append(String.format(Locale.ROOT, "%s x %d..%d: %d", label, column * COLUMN_PX, column * COLUMN_PX + COLUMN_PX - 1, sorted.get(i).getValue()));
            if (threats != null) {
                String best = "";
                int most = 0;
                for (var e : threats.get(column).entrySet()) if (e.getValue() > most) { most = e.getValue(); best = e.getKey(); }
                s.append(", nearest ").append(best);
            }
            s.append('\n');
        }
    }

    private static void writeReport(List<RoomResult> results) throws IOException {
        StringBuilder s = new StringBuilder("Blind runner: " + RUNS + " seeded runs per room, hold right, random jumps, " + (int) LIMIT_SECONDS
            + " s; x is room-relative, columns of " + COLUMN_PX + " px\n\n");
        for (RoomResult r : results) s.append(roomReport(r));
        s.append("\nRooms with no threat object: ");
        for (RoomResult r : results) if (r.threats == 0) s.append(r.key).append(" (passes ").append(r.passes).append(") ");
        s.append('\n');
        Path file = Path.of(REPORT_FILE);
        Files.createDirectories(file.getParent());
        Files.writeString(file, s.toString());
    }
}
