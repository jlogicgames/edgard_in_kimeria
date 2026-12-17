package com.jlogicsoftware.kimeria.world;

import com.jlogicsoftware.kimeria.KimeriaGame;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.Sweep;
import com.jlogicsoftware.kimeria.world.RoomTraces.Room;
import com.jlogicsoftware.kimeria.world.RoomTraces.Trace;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The trace baseline of #977 (D286): {@link RoomTraces} runs every Forest room 120 times, 100 with a seeded blind hero and 20 with an armed one, and the result must equal the
 * committed {@code src/test/resources/baseline/<level>/traces.txt}. Modes, by the system property {@code traces.mode} (Gradle: {@code ./gradlew :core:roomTraces}):
 * <ul>
 * <li>{@code exact} (default): every run equal in end, frame, position bits and hash. For steps that must not change play.</li>
 * <li>{@code report} ({@code -Ptraces.report}): never fails on a difference; counts per room the runs that differ in end, frame, position and hash, to
 * {@code build/reports/room-traces.txt}. For steps that move rooms to x 0, where only the end and the frame of a run are comparable (rounding).</li>
 * <li>{@code update} ({@code -Ptraces.update}): rewrites the record.</li>
 * </ul>
 * {@code src/test/resources/baseline/README.md} says what the record holds. The other tests are the sample of {@code :core:test}: the record is the same
 * twice, a fresh level gives the runs of a reused one, and the order of the rooms does not matter. Every run on a fresh level is compared by one
 * sweep class per level, {@code Forest0FreshTracesTest} and on ({@link FreshLevelTraces}).
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class RoomTracesTest {
    private static final Path DIR = Path.of("src/test/resources/baseline"), REPORT = Path.of("build/reports/room-traces.txt");
    private static final String MODE = System.getProperty("traces.mode", "exact");
    static final int MAX_LISTED = 12;
    /** The sample: a mover room, a wolf room, the boss room and two caves; they stand for the different objects. */
    private static final List<String> SAMPLE = List.of("forest-1-escalators", "forest-wolfrun", "forest-boss", "forest-burrow-cave", "forest-ruts-cave");

    private final HeadlessLevelHarness harness = new HeadlessLevelHarness();
    private final RoomTraces traces = new RoomTraces(harness);

    @BeforeAll void setUp() { harness.setUp(); }
    @AfterAll void tearDown() { harness.restoreGlobals(); }

    /** The record of one level, in a folder of its own, so two changes to two levels never meet in a file. */
    private static Path record(String level) { return DIR.resolve(level).resolve("traces.txt"); }

    private static String text(Map<String, List<Trace>> record) {
        StringBuilder s = new StringBuilder();
        for (var e : record.entrySet()) {
            s.append("# ").append(e.getKey()).append('\n');
            for (Trace t : e.getValue()) s.append(t.line()).append('\n');
        }
        return s.toString();
    }

    static Map<String, List<Trace>> read() throws IOException {
        Map<String, List<Trace>> record = new LinkedHashMap<>();
        for (String level : KimeriaGame.levelNames()) {
            Path file = record(level);
            assertTrue(Files.exists(file), file + " is missing: run ./gradlew :core:roomTraces -Ptraces.update");
            List<Trace> current = null;
            for (String line : Files.readAllLines(file)) {
                if (line.isEmpty()) continue;
                if (line.startsWith("# ")) assertNull(record.put(line.substring(2), current = new ArrayList<>()), line + " is recorded twice");
                else current.add(Trace.parse(line));
            }
        }
        return record;
    }

    /** The first field in which two traces differ, or null: end, frame, x, y (position), then the hash of the whole run. */
    static String firstDifference(Trace want, Trace got) {
        if (want.end() != got.end()) return "end: record " + want.end() + ", now " + got.end();
        if (want.frame() != got.frame()) return "frame: record " + want.frame() + ", now " + got.frame();
        if (want.xBits() != got.xBits()) return "x: record " + want.x() + ", now " + got.x();
        if (want.yBits() != got.yBits()) return "y: record " + want.y() + ", now " + got.y();
        if (want.hash() != got.hash()) return "same end, frame and last position, but another path (hash of every frame)";
        return null;
    }

    @Test void everyRoomMatchesTheRecord() throws IOException {
        Map<String, List<Trace>> now = new LinkedHashMap<>();
        Map<String, Map<String, List<Trace>>> levels = new LinkedHashMap<>();
        List<String> names = new ArrayList<>();
        for (Room room : traces.rooms()) {
            assertNull(now.put(room.name(), traces.record(room)), "room name " + room.name() + " is not unique");
            levels.computeIfAbsent(room.map(), level -> new LinkedHashMap<>()).put(room.name(), now.get(room.name()));
            names.add(room.name());
        }
        if (MODE.equals("update")) {
            for (var level : levels.entrySet()) { Files.createDirectories(record(level.getKey()).getParent()); Files.writeString(record(level.getKey()), text(level.getValue())); }
            return;
        }
        Map<String, List<Trace>> record = read();
        assertEquals(new TreeSet<>(record.keySet()), new TreeSet<>(names), "the rooms of the record and of the game differ"); // not their order: a list of rooms puts its caves in the order of their portals (#977)
        if (MODE.equals("report")) { report(record, now); return; }
        assertEquals("exact", MODE, "traces.mode is exact, report or update");
        List<String> failures = new ArrayList<>();
        int differing = 0, rooms = 0;
        for (var e : record.entrySet()) {
            int n = 0, first = -1;
            String why = null;
            for (int run = 0; run < RoomTraces.RUNS; run++) {
                String d = firstDifference(e.getValue().get(run), now.get(e.getKey()).get(run));
                if (d == null) continue;
                if (n++ == 0) { first = run; why = d; }
            }
            if (n == 0) continue;
            differing += n;
            if (rooms++ < MAX_LISTED) failures.add("room " + e.getKey() + ": " + n + " of " + RoomTraces.RUNS + " runs differ; first is run " + first + " (seed " + traces.seed(e.getKey(), first) + "), " + why);
        }
        if (differing > 0) fail(differing + " of " + names.size() * RoomTraces.RUNS + " runs in " + rooms + " rooms differ from the record in " + DIR + ":\n" + String.join("\n", failures)
            + (rooms > failures.size() ? "\n... and " + (rooms - failures.size()) + " more rooms" : ""));
    }

    private static void report(Map<String, List<Trace>> record, Map<String, List<Trace>> now) throws IOException {
        StringBuilder s = new StringBuilder("Runs that differ from the record, of " + RoomTraces.RUNS + " per room (end; frame, which an end implies; position; path hash)\n");
        StringBuilder changed = new StringBuilder("\nEvery run whose end or frame differs: room, run, the record's, now\n");
        int[] total = new int[4];
        for (var e : record.entrySet()) {
            int[] n = new int[4];
            for (int run = 0; run < RoomTraces.RUNS; run++) {
                Trace want = e.getValue().get(run), got = now.get(e.getKey()).get(run);
                if (want.end() != got.end()) n[0]++;
                if (want.end() != got.end() || want.frame() != got.frame()) {
                    n[1]++;
                    changed.append(String.format("%s %d: %s %d, %s %d%n", e.getKey(), run, want.end(), want.frame(), got.end(), got.frame()));
                }
                if (want.xBits() != got.xBits() || want.yBits() != got.yBits()) n[2]++;
                if (want.hash() != got.hash()) n[3]++;
            }
            for (int i = 0; i < 4; i++) total[i] += n[i];
            if (n[3] > 0 || n[2] > 0) s.append(String.format("%-28s end %3d  frame %3d  position %3d  hash %3d%n", e.getKey(), n[0], n[1], n[2], n[3]));
        }
        s.append(String.format("%nTotal of %d runs: end %d, frame %d, position %d, hash %d%n", record.size() * RoomTraces.RUNS, total[0], total[1], total[2], total[3]));
        Files.createDirectories(REPORT.getParent());
        Files.writeString(REPORT, s.append(changed).toString());
        System.out.println(s);
    }

    private List<Room> sample() {
        List<Room> all = traces.rooms(), sample = new ArrayList<>();
        for (String name : SAMPLE) sample.add(all.stream().filter(r -> r.name().equals(name)).findFirst().orElseThrow(() -> new AssertionError("sample room " + name + " is gone")));
        return sample;
    }

    @Test void theRecordIsTheSameTwiceAndInAnyOrder() throws IOException {
        Map<String, List<Trace>> record = read();
        List<Room> rooms = sample();
        List<List<Trace>> first = new ArrayList<>();
        for (Room room : rooms) first.add(traces.record(room));
        for (int i = rooms.size() - 1; i >= 0; i--) {
            List<Trace> again = traces.record(rooms.get(i));
            for (int run = 0; run < RoomTraces.RUNS; run++) {
                assertNull(firstDifference(first.get(i).get(run), again.get(run)), rooms.get(i).name() + " run " + run + ": twice in a row, in reverse order");
                if (MODE.equals("exact")) assertNull(firstDifference(record.get(rooms.get(i).name()).get(run), again.get(run)), rooms.get(i).name() + " run " + run + " against the record");
            }
        }
    }

    @Test void aFreshLevelGivesTheRunsOfAReusedOne() {
        for (Room room : sample()) {
            List<Trace> reused = traces.record(room);
            for (int run = 0; run < 12 + 12; run++) {
                int n = run < 12 ? run : RoomTraces.BLIND + run - 12;   // twelve blind runs and the first twelve armed ones
                assertNull(firstDifference(reused.get(n), traces.recordFresh(room, n)), room.name() + " run " + n + ": fresh against reused");
            }
        }
    }

    /** The sweep over every run on a fresh level is one class per level ({@link FreshLevelTraces}: a nightly slice takes whole classes), so no level may lack its own, and each must run the level it is named for. */
    @Test void everyLevelHasItsSweepOnFreshLevels() throws ReflectiveOperationException {
        for (String level : KimeriaGame.levelNames()) {
            String name = getClass().getPackageName() + "." + Character.toUpperCase(level.charAt(0)) + level.substring(1).replace("-", "") + "FreshTracesTest";
            Class<?> sweep = Class.forName(name);
            assertTrue(FreshLevelTraces.class.isAssignableFrom(sweep), name);
            var constructor = sweep.getDeclaredConstructor();
            constructor.setAccessible(true);
            assertEquals(level, ((FreshLevelTraces) constructor.newInstance()).level, name + " sweeps another level");
            assertTrue(sweep.getDeclaredMethod("everyRunOnAFreshLevelEqualsTheRecord").isAnnotationPresent(Sweep.class), name + " holds no sweep");
        }
    }
}
