package com.jlogicsoftware.kimeria.world;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Measures how hard every ordinary room and every cave of the Forest is (#1013) and writes a line each to {@code build/room-difficulty.tsv}. It judges nothing
 * and is far too long for {@code :core:check} (about ten minutes on all the processors), so it runs only when it is asked for; the number is the tries on each of the four seeds:
 *
 * <pre>{@code ROOM_DIFFICULTY=1000 ./gradlew :core:test --tests '*RoomDifficultyTest'}</pre>
 *
 * Add {@code ROOM_DIFFICULTY_ONLY=forest-4/forest-watch,forest-ruts-cave} for some rooms only. The columns stand at {@link RoomDifficulty#main}.
 *
 * <p>The forecast of the author's time ({@link RoomForecast}), into {@code build/room-forecast.txt} (about five minutes), after each part of #1103 to #1105 is built:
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
        else { specs.addAll(RoomDifficulty.caves()); specs.addAll(RoomDifficulty.rooms()); }
        measure("room-difficulty.tsv", specs, System.getenv("ROOM_DIFFICULTY"));
    }

    @Test @EnabledIfEnvironmentVariable(named = "ROOM_FORECAST", matches = "[0-9]+")
    void theAuthorsTimeIsForetold() throws Exception {
        List<String> specs = new ArrayList<>(RoomDifficulty.DENS);
        specs.addAll(RoomDifficulty.caves());
        specs.addAll(RoomDifficulty.rooms());
        Path out = measure("room-sweep.tsv", specs, "sweep", System.getenv("ROOM_FORECAST"));
        String played = System.getenv("ROOM_FORECAST_PLAYED"), report = RoomForecast.report(RoomForecast.read(Files.readAllLines(out)), played == null ? 0 : Double.parseDouble(played));
        Files.writeString(out.resolveSibling("room-forecast.txt"), report);
        System.out.println(report);
    }

    /** A line for every room into {@code build/<file>}; {@code how} is what {@link RoomDifficulty#main} takes before the file. */
    private static Path measure(String file, List<String> specs, String... how) throws Exception {
        Path out = Files.createDirectories(Path.of("../build").normalize()).resolve(file);
        Files.deleteIfExists(out);
        // one process a room: the game keeps its input and its files in statics, so two rooms cannot be played side by side in one
        Deque<String> left = new ArrayDeque<>(specs);
        List<Process> running = new ArrayList<>();
        try {
            while (!left.isEmpty() || !running.isEmpty()) {
                running.removeIf(p -> !p.isAlive());
                while (!left.isEmpty() && running.size() < Math.max(1, Runtime.getRuntime().availableProcessors() - 1)) running.add(start(out, left.poll(), how));
                Thread.sleep(200);
            }
        } finally { running.forEach(Process::destroy); }
        List<String> lines = Files.readAllLines(out);
        assertEquals(specs.size(), lines.size(), "a line a room");
        assertTrue(lines.stream().noneMatch(l -> l.contains("\tFAILED\t")), "every room has a usable route: " + out);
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
