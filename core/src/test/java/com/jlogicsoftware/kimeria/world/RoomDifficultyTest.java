package com.jlogicsoftware.kimeria.world;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Measures how hard every ordinary room and every cave of the Forest is (#1013) and writes a line each to {@code build/room-difficulty.tsv}, where the column {@code share} is the result. It judges nothing
 * and is far too long for {@code :core:check} (about ten minutes on all the processors, as is the forecast below), so it runs only when it is asked for; the number is the tries on each of the four seeds:
 *
 * <pre>{@code ROOM_DIFFICULTY=1000 ./gradlew :core:test --tests '*RoomDifficultyTest'}</pre>
 *
 * Add {@code ROOM_DIFFICULTY_ONLY=forest-4/forest-watch,forest-ruts-cave} for some rooms only: they go to {@code build/room-difficulty-only.tsv}. The columns stand at {@link RoomDifficulty#main}.
 *
 * <p>The forecast of the author's time ({@link RoomForecast}), into {@code build/room-forecast.txt}, after each part of #1103 to #1105 is built:
 *
 * <pre>{@code ROOM_FORECAST=250 ./gradlew :core:test --tests '*RoomDifficultyTest'}</pre>
 *
 * With {@code ROOM_FORECAST_PLAYED=50.87} (minutes the author took on this very build) it also says which imprecision explains them.
 */
@Tag("difficulty")
class RoomDifficultyTest {
    @Test @EnabledIfEnvironmentVariable(named = "ROOM_DIFFICULTY", matches = "[0-9]+")
    void everyRoomIsMeasured() throws Exception {
        String only = System.getenv("ROOM_DIFFICULTY_ONLY");
        List<String> specs = new ArrayList<>();
        if (only != null) specs.addAll(List.of(only.split(",")));
        else { everyCaveIsKnown(); specs.addAll(RoomDifficulty.caves()); specs.addAll(RoomDifficulty.rooms()); }
        measure(only != null ? "room-difficulty-only.tsv" : "room-difficulty.tsv", RoomDifficulty.HEADER, specs, System.getenv("ROOM_DIFFICULTY"));
    }

    @Test @EnabledIfEnvironmentVariable(named = "ROOM_FORECAST", matches = "[0-9]+")
    void theAuthorsTimeIsForetold() throws Exception {
        everyCaveIsKnown();
        List<String> specs = new ArrayList<>(RoomDifficulty.DENS);
        specs.addAll(RoomDifficulty.caves());
        specs.addAll(RoomDifficulty.rooms());
        Path out = measure("room-sweep.tsv", RoomDifficulty.sweepHeader(), specs, "sweep", System.getenv("ROOM_FORECAST"));
        String played = System.getenv("ROOM_FORECAST_PLAYED"), report = RoomForecast.report(RoomForecast.read(Files.readAllLines(out)), played == null ? 0 : Double.parseDouble(played));
        Files.writeString(out.resolveSibling("room-forecast.txt"), report);
        System.out.println(report);
    }

    private static void everyCaveIsKnown() throws Exception {
        Set<String> known = new TreeSet<>(RoomDifficulty.caves());
        known.addAll(RoomDifficulty.DENS);
        assertEquals(RoomDifficulty.cavesOfTheMaps(), known, "the caves of the maps and those RoomDifficulty has a route for");
    }

    /**
     * A line for every room, in the order of {@code specs}, under {@code header} into {@code build/<file>}, which is replaced only when every room has been measured.
     * {@code how} is what {@link RoomDifficulty#main} takes before the file.
     */
    private static Path measure(String file, String header, List<String> specs, String... how) throws Exception {
        Path out = Files.createDirectories(Path.of("../build").normalize()).resolve(file), part = out.resolveSibling(file + ".part");
        Files.deleteIfExists(part);
        // one process a room: the game keeps its input and its files in statics, so two rooms cannot be played side by side in one
        Deque<String> left = new ArrayDeque<>(specs);
        List<Process> running = new ArrayList<>();
        try {
            while (!left.isEmpty() || !running.isEmpty()) {
                running.removeIf(p -> !p.isAlive());
                while (!left.isEmpty() && running.size() < Math.max(1, Runtime.getRuntime().availableProcessors() - 1)) running.add(start(part, left.poll(), how));
                Thread.sleep(200);
            }
        } finally { running.forEach(Process::destroy); }
        Map<String, String> lines = new HashMap<>();
        if (Files.exists(part)) for (String line : Files.readAllLines(part)) lines.put(line.substring(0, line.indexOf('\t')), line);
        assertEquals(List.of(), specs.stream().filter(s -> !lines.containsKey(s)).toList(), "rooms whose process died without a line (run one alone to see why: RoomDifficulty.main)");
        assertEquals(List.of(), specs.stream().map(lines::get).filter(l -> l.contains("\tFAILED\t")).toList(), "rooms without a usable route");
        List<String> table = new ArrayList<>(List.of(header));
        specs.forEach(s -> table.add(lines.get(s)));
        Files.write(out, table);
        Files.delete(part);
        return out;
    }

    private static Process start(Path out, String spec, String... how) throws Exception {
        List<String> command = new ArrayList<>(List.of(ProcessHandle.current().info().command().orElse("java"), "-Xmx1g", "--enable-native-access=ALL-UNNAMED", "-cp", System.getProperty("java.class.path"),
            RoomDifficulty.class.getName()));
        command.addAll(List.of(how));
        command.addAll(List.of(out.toString(), spec));
        return new ProcessBuilder(command).redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.DISCARD).start();
    }
}
